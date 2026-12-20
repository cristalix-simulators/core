package dev.matswuuu.simulator.quest;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.Mod;
import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.element.HudService;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.quest.hud.QuestHud;
import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.render.context.type.Overlay;
import lombok.Getter;

import java.util.LinkedHashSet;
import java.util.Set;

public class QuestMenuManager implements Bean {

    private static final String STATE_KEY = "questHud";
    private static final String HIDDEN = "hidden";
    private static final String COLLAPSED = "collapsed";

    // Assigned above the two elements built from `this` below, so a constructor that reads this bean
    // cannot see a null set: a field initialiser hands out `this` before the constructor body runs, and
    // declaration order is the only thing that decides what is initialised by that point. Neither
    // constructor reads the manager today, and this keeps that true without anyone having to re-check.
    //
    // Which cards the player has hidden and which they have folded to their title. Presentation state,
    // not game state: the server still owns every quest's content. Ids for quests that no longer exist
    // are kept rather than pruned, because these sets are only ever the player's own toggles and dropping
    // stale ids would mean depending on a quest list this bean has no business knowing about.
    private Set<String> hidden = new LinkedHashSet<>();
    private Set<String> collapsed = new LinkedHashSet<>();

    @Getter
    private final QuestMenu questMenu = new QuestMenu(this);
    @Getter
    private final QuestHud questHud = new QuestHud(this);

    private QuestHudPayload lastPayload;
    private boolean notificationsSuppressed;
    private boolean hidePinnedQuestsOnNotifications = true;

    @Override
    public void init() {
        MessageService.registerListener(
                QuestMenuPayload.class, QuestMenuPayload.OPEN_MENU,
                payload -> {
                    questMenu.setPayload(payload);
                    questMenu.open();
                }
        );

        JsonObject data = SimulatorMod.get().getData();
        if (data.has(STATE_KEY)) {
            JsonObject state = data.getAsJsonObject(STATE_KEY);
            this.hidden = fromArray(state.getAsJsonArray(HIDDEN));
            this.collapsed = fromArray(state.getAsJsonArray(COLLAPSED));
        }

        // HudService's updaters map is field-initialised and only read when a payload arrives, so
        // registering during mod load is what closes the window in which "quest-hud" is an unknown id
        // and invokeUpdater would throw IllegalStateException. That holds regardless of whether this
        // init runs before or after HudService's own.
        Mod.get().getBean(HudService.class)
                .registerHudUpdater(QuestHudPayload.KEY, QuestHudPayload.class, this::apply);

        MessageService.registerListener(
                SimulatorPlayerSettings.class, "sim:ref-settings",
                settings -> {
                    this.hidePinnedQuestsOnNotifications = settings.isHidePinnedQuestsOnNotifications();
                    applyQuestHudSuppression();
                }
        );

        Mod.get().getBean(NotificationService.class)
                .addVisibilityListener(suppressed -> {
                    this.notificationsSuppressed = suppressed;
                    applyQuestHudSuppression();
                });

        // init() runs on the mod's background load thread, and Overlay is main-thread owned: a lazy
        // singleton over a non-volatile field, whose constructor registers a render event.
        Enginex.getMinecraft().execute(() -> Overlay.add(questHud));
    }

    @Override
    public void destroy() {
        JsonObject state = new JsonObject();
        state.add(HIDDEN, toArray(hidden));
        state.add(COLLAPSED, toArray(collapsed));
        SimulatorMod.get().getData().add(STATE_KEY, state);
    }

    private static JsonArray toArray(Set<String> values) {
        JsonArray array = new JsonArray();
        for (String value : values) {
            array.add(value);
        }
        return array;
    }

    private static Set<String> fromArray(JsonArray array) {
        Set<String> set = new LinkedHashSet<>();
        for (JsonElement element : array) {
            set.add(element.getAsString());
        }
        return set;
    }

    private void apply(QuestHudPayload payload) {
        lastPayload = payload;
        questHud.apply(payload, collapsed);
    }

    public void togglePin(String questId) {
        if (hidden.contains(questId)) {
            hidden.remove(questId);
        } else {
            hidden.add(questId);
        }
        reapply();
    }

    /**
     * Whether the quest's HUD card is pinned rather than hidden.
     *
     * <p>Named here so the inversion lives in one place: the set is called {@code hidden}, so pinned
     * means <em>absent</em> from it. {@link QuestHud#apply} and {@link QuestInfoModal} both ask here
     * rather than repeating the negation.
     */
    public boolean isPinned(String questId) {
        return !hidden.contains(questId);
    }

    public void toggleCollapse(String questId) {
        if (!collapsed.remove(questId)) {
            collapsed.add(questId);
        }
        reapply();
    }

    /**
     * Moves the quest HUD down by {@code offsetY}, for a game that puts its own HUD above it in the
     * top-right corner.
     */
    public void setHudOffsetY(double offsetY) {
        questHud.setTopOffset(offsetY);
    }

    private void applyQuestHudSuppression() {
        questHud.setAlpha(notificationsSuppressed && hidePinnedQuestsOnNotifications ? 0 : 1);
    }

    /** Re-renders from the last snapshot so a toggle takes effect without waiting for the next push. */
    private void reapply() {
        if (lastPayload != null) {
            questHud.apply(lastPayload, collapsed);
        }
    }

}
