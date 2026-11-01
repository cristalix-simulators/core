package dev.matswuuu.simulator.world.listener;

import dev.matswuuu.message.event.ModLoadedEvent;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.CooldownUtils;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.simulator.world.zone.ZoneIntersectionService;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;

@Slf4j
public class WorldListener implements Listener {

    private final SimulatorWorldService worldService;
    private final ZoneIntersectionService zoneIntersectionService;

    public WorldListener(SimulatorWorldService worldService,
                         ZoneIntersectionService zoneIntersectionService) {
        this.worldService = worldService;
        this.zoneIntersectionService = zoneIntersectionService;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        SimulatorWorld simulatorWorld = simulatorPlayer.getCurrentWorld();
        if (simulatorWorld == null) {
            simulatorWorld = worldService.getWorld(player.getWorld()).orElse(null);
            simulatorPlayer.setCurrentWorld(simulatorWorld);
        }
    }

    @EventHandler
    public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        World world = player.getWorld();
        SimulatorWorld simulatorWorld = worldService.getWorld(world).orElse(null);
        simulatorPlayer.setCurrentWorld(simulatorWorld);
        if (simulatorPlayer.isModsLoaded()) {
            zoneIntersectionService.sendZones(simulatorPlayer, simulatorWorld);
        }
    }

    @EventHandler
    public void onModLoaded(ModLoadedEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        zoneIntersectionService.sendZones(simulatorPlayer, simulatorPlayer.getCurrentWorld());
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        SimulatorWorld simulatorWorld = simulatorPlayer.getCurrentWorld();

        if (event.getTo().getY() <= simulatorWorld.getTeleportY()) {
            worldService.teleport(simulatorPlayer, simulatorWorld);
        }
    }

}
