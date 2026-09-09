package dev.matswuuu.simulator.rebirth.listener;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.RebirthService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class PlayerJoinRewardListener implements Listener {

    private final RebirthService rebirthService;

    public PlayerJoinRewardListener(RebirthService rebirthService) {
        this.rebirthService = rebirthService;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (simulatorPlayer != null) {
            rebirthService.restoreRewards(simulatorPlayer);
        }
    }

}
