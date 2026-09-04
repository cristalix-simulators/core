package dev.matswuuu.simulator.settings;

import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import ru.cristalix.core.spectate.ISpectateService;

@Slf4j
public class HidePlayerSettingsHandler implements UpdateSettingsHandler {

    private final Plugin plugin;
    private final ISpectateService spectateService;

    public HidePlayerSettingsHandler(Plugin plugin,
                                     ISpectateService spectateService) {
        this.plugin = plugin;
        this.spectateService = spectateService;
    }

    @Override
    public void onUpdate(SimulatorPlayer simulatorPlayer, SimulatorPlayerSettings settings) {
        Player player = simulatorPlayer.getPlayer();
        boolean hide = settings.isHidePlayers();

        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other == player) {
                continue;
            }
            if (hide) {
                player.hidePlayer(plugin, other);
            } else if (!spectateService.isSpectating(other.getUniqueId())) {
                player.showPlayer(plugin, other);
            }
        }

        log.info("Updated player visibility. playerId={}, hidePlayers={}", simulatorPlayer.getId(), hide);
    }

}
