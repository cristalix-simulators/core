package dev.matswuuu.simulator.tutorial;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.tutorial.handler.EntityTutorialHintHandler;
import dev.matswuuu.simulator.tutorial.handler.LocationTutorialHintHandler;
import dev.matswuuu.simulator.tutorial.handler.TutorialHintHandler;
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

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class TutorialService implements Bean {

    private static TutorialService INSTANCE;
    private final Set<String> readTutorials = new HashSet<>();
    private final Map<String, TutorialHintHandler<?>> hintHandlers = new HashMap<>();

    public TutorialService() {
        INSTANCE = this;
    }

    public static TutorialService get() {
        return INSTANCE;
    }

    @Override
    public void init() {
        MessageService.registerListener(
                ShowTutorialHintPayload.class, ShowTutorialHintPayload.SHOW,
                payload -> {
                    HintData hintData = payload.getHintData();
                    getHintHandler(hintData.getHandlerId()).showHint(hintData);
                }
        );
        MessageService.registerListener(
                ShowTutorialHintPayload.class, ShowTutorialHintPayload.REMOVE,
                payload -> {
                    HintData hintData = payload.getHintData();
                    getHintHandler(hintData.getHandlerId()).removeHint(hintData);
                }
        );

        JsonObject data = SimulatorMod.get().getData();
        if (data.has("readTutorials")) {
            data.getAsJsonArray("readTutorials").asList().stream()
                    .map(JsonElement::getAsString)
                    .forEach(readTutorials::add);
        }

        Enginex.registerEvent(ChatSend.class, event -> {
            if (event.getMessage().equals("/reset-my-tutorials")) {
                readTutorials.clear();
                Enginex.sendChatMessage("Done.");
            }
        });

        registerHintHandler("entity", new EntityTutorialHintHandler());
        registerHintHandler("location", new LocationTutorialHintHandler());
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

    public Button infoButton(String topicId, TutorialSequence tutorialSequence) {
        TutorialButton button = new TutorialButton("?");
        button.setSize(new V3(38, 38))
                .setPos(new V3(-14, 14))
                .setOriginAndAlign(Relative.TOP_RIGHT)
                .setTooltip(SimulatorI18n.of(SimulatorI18n.TUTORIAL_INFO_TOOLTIP));
        button.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (topicId != null) {
                open(topicId, true);
            }
            if (tutorialSequence != null) {
                tutorialSequence.replay();
            }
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

    private static class TutorialButton extends Button {

        public TutorialButton(String text) {
            super(text);
        }

        @Override
        public V3 getAbsoluteScale() {
            return scale;
        }

    }

}
