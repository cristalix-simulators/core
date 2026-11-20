package dev.matswuuu.simulator.tutorial;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.tutorial.handler.TutorialHintHandler;
import dev.matswuuu.simulator.tutorial.handler.WorldTutorialHintHandler;
import dev.matswuuu.simulator.tutorial.hint.HintData;
import dev.matswuuu.wada.tutorial.TutorialManager;
import dev.matswuuu.wada.tutorial.TutorialModal;
import dev.matswuuu.wada.tutorial.event.ReadTutorialEvent;
import dev.xdark.clientapi.event.chat.ChatSend;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.screen.AbstractGuiScreen;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public class TutorialService implements Bean {

    private static TutorialService INSTANCE;
    private final Set<String> readTutorials = new HashSet<>();
    private final Map<String, TutorialHintHandler<?>> hintHandlers = new HashMap<>();
    private final Set<HintData> shownHints = new LinkedHashSet<>();
    private final Set<TutorialSequence> sequences = Collections.newSetFromMap(new WeakHashMap<>());
    private boolean hintsHidden;

    public TutorialService() {
        INSTANCE = this;
    }

    public static TutorialService get() {
        return INSTANCE;
    }

    @Override
    public void init() {
        TutorialManager.init();

        MessageService.registerListener(
                ShowTutorialHintPayload.class, ShowTutorialHintPayload.SHOW,
                payload -> payload.getHints().forEach(this::showHint)
        );
        MessageService.registerListener(
                ShowTutorialHintPayload.class, ShowTutorialHintPayload.REMOVE,
                payload -> payload.getHints().forEach(this::removeHint)
        );
        MessageService.registerListener(
                SimulatorPlayerSettings.class, "sim:ref-settings",
                settings -> setHintsHidden(settings.isHideHints())
        );

        JsonObject data = SimulatorMod.get().getData();
        if (data.has("readTutorials")) {
            data.getAsJsonArray("readTutorials").asList().stream()
                    .map(JsonElement::getAsString)
                    .forEach(readTutorials::add);
        }

        Enginex.registerEvent(ChatSend.class, event -> {
            if (event.getMessage().equals("/reset-my-tutorials")) {
                event.setCancelled(true);
                readTutorials.clear();
                Enginex.sendChatMessage("Done.");
            }
        });

        WorldTutorialHintHandler worldHintHandler = new WorldTutorialHintHandler();
        registerHintHandler("entity", worldHintHandler);
        registerHintHandler("location", worldHintHandler);
    }

    @Override
    public void destroy() {
        JsonObject data = SimulatorMod.get().getData();
        JsonArray array;
        if (data.has("readTutorials")) {
            array = data.getAsJsonArray("readTutorials");
        } else  {
            array = new JsonArray();
        }
        data.add("readTutorials", array);

        readTutorials.forEach(array::add);
    }

    public TutorialModal tutorialModal(AbstractGuiScreen screen) {
        TutorialModal modal = new TutorialModal(screen);
        modal.getTutorialElement().registerEvent(ReadTutorialEvent.class, event -> {
            String id = event.getElement().getId();
            readTutorials.add(id);
        });
        return modal;
    }

    public Button infoButton(TutorialSequence tutorialSequence) {
        Button button = new Button("?") {
            @Override
            public V3 getAbsoluteScale() {
                return scale;
            }
        };
        button.setId("tutorial-button")
                .setSize(new V3(38, 38))
                .setPos(new V3(-14, 14))
                .setOriginAndAlign(Relative.TOP_RIGHT)
                .setTooltip(SimulatorI18n.TUTORIAL_INFO_TOOLTIP);
        button.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (tutorialSequence.getId() != null) {
                open(tutorialSequence.getId(), true);
            }
            tutorialSequence.replay();
        });
        return button;
    }

    public boolean open(String topicId, boolean force) {
        if (!hasRead(topicId) || force) {
            TutorialManager.open(topicId);
            return true;
        } else {
            return false;
        }
    }

    public void addRead(String topicId) {
        readTutorials.add(topicId);
    }

    public boolean hasRead(String topicId) {
        return readTutorials.contains(topicId);
    }

    public boolean isHintsHidden() {
        return hintsHidden;
    }

    /**
     * Remembers a sequence that has shown a hint, so it can be stopped when hints get hidden.
     */
    public void trackSequence(TutorialSequence sequence) {
        sequences.add(sequence);
    }

    private void showHint(HintData hint) {
        shownHints.add(hint);
        if (!hintsHidden) {
            getHintHandler(hint.getHandlerId()).showHint(hint);
        }
    }

    private void removeHint(HintData hint) {
        shownHints.remove(hint);
        getHintHandler(hint.getHandlerId()).removeHint(hint);
    }

    /**
     * Server hints keep being tracked while hidden, so they come back once hints are shown again.
     */
    private void setHintsHidden(boolean hidden) {
        if (hintsHidden == hidden) return;
        hintsHidden = hidden;

        List<HintData> hints = new ArrayList<>(shownHints);
        if (hidden) {
            hints.forEach(hint -> getHintHandler(hint.getHandlerId()).removeHint(hint));
            new ArrayList<>(sequences).forEach(TutorialSequence::stop);
        } else {
            hints.forEach(hint -> getHintHandler(hint.getHandlerId()).showHint(hint));
        }
    }

    public void registerHintHandler(String id, TutorialHintHandler<?> hintHandler) {
        hintHandlers.put(id, hintHandler);
    }

    @SuppressWarnings("unchecked")
    public <T extends HintData> TutorialHintHandler<T> getHintHandler(String handlerId) {
        TutorialHintHandler<T> tutorialHintHandler =
                (TutorialHintHandler<T>) hintHandlers.get(handlerId);
        if (tutorialHintHandler == null) {
            throw new IllegalStateException("Tutorial hint handler not found for id " + handlerId);
        }
        return tutorialHintHandler;
    }

}
