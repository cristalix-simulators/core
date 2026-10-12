package dev.matswuuu.simulator.world.listener;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.event.ModLoadedEvent;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.CooldownUtils;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.simulator.world.payload.WorldZonesPayload;
import dev.matswuuu.simulator.world.payload.ZoneData;
import dev.matswuuu.simulator.world.zone.ZoneDataMapper;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerMoveEvent;

import java.util.List;

@Slf4j
public class WorldListener implements Listener {

    private final SimulatorWorldService worldService;
    private final MessageService messageService;

    public WorldListener(SimulatorWorldService worldService, MessageService messageService) {
        this.worldService = worldService;
        this.messageService = messageService;
    }

    @EventHandler
    public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        World world = player.getWorld();
        SimulatorWorld simulatorWorld = worldService.getWorld(world).orElse(null);
        simulatorPlayer.setCurrentWorld(simulatorWorld);
        if (simulatorPlayer.isModsLoaded()) {
            sendZones(player, simulatorWorld);
        }
    }

    @EventHandler
    public void onModLoaded(ModLoadedEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        SimulatorWorld simulatorWorld = simulatorPlayer.getCurrentWorld();
        if (simulatorWorld == null) {
            simulatorWorld = worldService.getWorld(player.getWorld()).orElse(null);
            simulatorPlayer.setCurrentWorld(simulatorWorld);
        }
        sendZones(player, simulatorWorld);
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

    private void sendZones(Player player, SimulatorWorld simulatorWorld) {
        if (simulatorWorld == null) {
            return;
        }
        List<ZoneData> zones = simulatorWorld.getMap().getZones().values().stream()
                .map(ZoneDataMapper::from)
                .toList();
        var payload = new WorldZonesPayload(simulatorWorld.getId(), zones);
        messageService.send(player, WorldZonesPayload.CHANNEL, payload);
    }

}
