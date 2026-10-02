package dev.matswuuu.simulator.quest.hud;

import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.Mod;
import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.element.HudService;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.render.context.type.Overlay;

/**
 * Owns the quest HUD: receives snapshots, tracks pin and collapse, and yields the top-right corner
 * to notifications.
 *
 * <p>Registered as a bean rather than owned by {@code QuestMenuManager}, because the HUD has its own
 * lifecycle and its own persistence, and the menu is opened on demand while this is always resident.
 *
 * <p>This bean assumes snapshot delivery and element clicks are serialised, and mutates {@code state}
 * and {@code questHud} on whichever thread delivers them. {@code sim:update-hud} arrives as a
 * {@code PluginMessage} and clicks are dispatched during render, so two paths do reach these fields;
 * whether {@code MessageService} hands them to the client thread could not be established from the
 * obfuscated dispatch site, so no marshalling is attempted. That is the same assumption
 * {@code HudService}, {@code MainHud}, {@code TopHud} and {@code NotificationService} already make on
 * the same path — deviating here would make this one HUD owner the odd one out on the strength of a
 * guess. {@code lastPayload} is volatile because it is written on the snapshot path and read on the
 * click path, which is the one field whose staleness would be observable.
 */
public class QuestHudService implements Bean {

    private final QuestHudState state = new QuestHudState();

    private QuestHud questHud;

    private volatile QuestHudPayload lastPayload;

    @Override
    public void init() {
        state.load(SimulatorMod.get().getData());

        questHud = new QuestHud(this::togglePin, this::toggleCollapse, this::toggleReveal);

        // HudService's updaters map is field-initialised and only read when a payload arrives, so
        // registering during mod load is what closes the window in which "quest-hud" is an unknown id
        // and invokeUpdater would throw IllegalStateException. That holds regardless of whether this
        // init runs before or after HudService's own.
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
        // Guarded even though questHud is assigned before Overlay.add is scheduled: this runs from
        // enginex event dispatch, and a throw there would propagate out of the tick body that
        // NotificationService drives, skipping the rest of it.
        if (questHud == null) {
            return;
        }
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
