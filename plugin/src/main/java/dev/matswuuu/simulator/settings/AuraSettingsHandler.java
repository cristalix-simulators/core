package dev.matswuuu.simulator.settings;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.aura.IAuraManager;
import gg.cristalix.wada.component.aura.data.Aura;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;

@Slf4j
public class AuraSettingsHandler implements UpdateSettingsHandler {

    private final IAuraManager auraManager;

    public AuraSettingsHandler() {
        this.auraManager = Wada.get().getAuraManager();
        auraManager.setVisibilityFilter(AuraSettingsHandler::isVisible);
    }

    @Override
    public void onUpdate(SimulatorPlayer simulatorPlayer, SimulatorPlayerSettings settings) {
        Player player = simulatorPlayer.getPlayer();
        auraManager.refreshOwnAura(player);
        auraManager.refreshOthersAuras(player);
        log.info("Refreshed player auras. playerId={}, hide={}", simulatorPlayer.getId(), settings.getAuras());
    }

    static boolean isVisible(Player viewer, Aura aura) {
        if (viewer == null || aura == null) {
            return true;
        }

        SimulatorPlayer simulatorPlayer = viewer.getBungeePlayer();
        if (simulatorPlayer == null) {
            return true;
        }

        SimulatorPlayerSettings settings = simulatorPlayer.getSettings();
        if (settings == null || settings.getAuras() == null) {
            return true;
        }
        return isVisible(settings.getAuras(), aura.getEntityId() == viewer.getEntityId());
    }

    static boolean isVisible(SimulatorPlayerSettings.Hide hide, boolean isOwn) {
        if (hide == null) {
            return true;
        }
        return switch (hide) {
            case ALL -> false;
            case SELF -> !isOwn;
            case OTHER -> isOwn;
            case NONE -> true;
        };
    }

}
