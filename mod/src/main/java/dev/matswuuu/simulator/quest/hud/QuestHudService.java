package dev.matswuuu.simulator.quest.hud;

import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.Mod;
import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.element.HudService;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.render.context.type.Overlay;
import lombok.Getter;

/**
 * Owns the quest HUD: receives snapshots, tracks pin and collapse, and yields the top-right corner
 * to notifications.
 *
 * <p>Registered as a bean rather than owned by {@code QuestMenuManager}, because the HUD has its own
 * lifecycle and its own persistence, and the menu is opened on demand while this is always resident.
 */
public class QuestHudService implements Bean {

    private final QuestHudState state = new QuestHudState();

    @Getter
    private QuestHud questHud;

    private QuestHudPayload lastPayload;

    @Override
    public void init() {
        state.load(SimulatorMod.get().getData());

        questHud = new QuestHud(this::togglePin, this::toggleCollapse, this::toggleReveal);

        // Registering here is safe against HudService's listener: Mod runs every bean's init in one
        // synchronous loop, so no payload can arrive between the two registrations.
        Mod.get().getBean(HudService.class)
                .registerHudUpdater(QuestHudPayload.KEY, QuestHudPayload.class, this::apply);

        Mod.get().getBean(NotificationService.class)
                .addVisibilityListener(questHud::setSuppressed);

        // Deferred: Overlay.add during construction races the render context being available.
        Enginex.getMinecraft().execute(() -> Overlay.add(questHud));
    }

    @Override
    public void destroy() {
        state.save(SimulatorMod.get().getData());
        if (questHud != null) {
            Overlay.remove(questHud);
        }
    }

    public void apply(QuestHudPayload payload) {
        if (payload == null) {
            return;
        }
        lastPayload = payload;
        if (questHud == null) {
            return;
        }
        questHud.apply(payload, state);
    }

    private void togglePin(String questId) {
        state.setPinned(questId, !state.isPinned(questId));
        reapply();
    }

    private void toggleCollapse(String questId) {
        state.toggleCollapsed(questId);
        reapply();
    }

    private void toggleReveal() {
        questHud.setRevealHidden(!questHud.isRevealHidden());
        reapply();
    }

    /** Re-renders from the last snapshot so a toggle takes effect without waiting for the next push. */
    private void reapply() {
        if (questHud != null && lastPayload != null) {
            questHud.apply(lastPayload, state);
        }
    }
}