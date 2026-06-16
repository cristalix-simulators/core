package dev.matswuuu.simulator.world.listener;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;

public class WorldListener implements Listener {

    private final SimulatorWorldService worldService;

    public WorldListener(SimulatorWorldService worldService) {
        this.worldService = worldService;
    }

    @EventHandler
    public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        World world = player.getWorld();
        SimulatorWorld simulatorWorld = worldService.getWorld(world).orElse(null);
        simulatorPlayer.setCurrentWorld(simulatorWorld);
    }

}
