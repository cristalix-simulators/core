package dev.matswuuu.simulator.settings;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import gg.cristalix.wada.Wada;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;

@Slf4j
public class AuraSettingsHandler implements UpdateSettingsHandler {

    @Override
    public void onUpdate(SimulatorPlayer simulatorPlayer, SimulatorPlayerSettings settings) {
        SimulatorPlayerSettings.Hide hide = settings.getAuras();
        if (hide != SimulatorPlayerSettings.Hide.SELF && hide != SimulatorPlayerSettings.Hide.ALL) {
            return;
        }

        Player player = simulatorPlayer.getPlayer();
        Wada.get().getAuraManager().removeEntityAura(player.getEntityId());
        log.info("Hidden player auras. playerId={}, hide={}", simulatorPlayer.getId(), hide);
    }

}
