package dev.matswuuu.simulator.visual;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import net.diamondden.api.PlayerSendLoadChunkEvent;
import net.diamondden.api.PlayerSendUnloadChunkEvent;
import org.bukkit.Chunk;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.*;

public class VisualObjectListener implements Listener {

    private final VisualObjectService visualObjectService;

    public VisualObjectListener(VisualObjectService visualObjectService) {
        this.visualObjectService = visualObjectService;
    }

    @EventHandler
    public void onPlayerSendLoadChunk(PlayerSendLoadChunkEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (simulatorPlayer == null) return;

        Chunk chunk = event.getChunk();
        var objectsInChunk = visualObjectService.getWorldObjects(chunk, simulatorPlayer);
        visualObjectService.addViewers(Set.of(simulatorPlayer), objectsInChunk);
    }

    @EventHandler
    public void onPlayerSendUnloadChunk(PlayerSendUnloadChunkEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (simulatorPlayer == null) return;

        Chunk chunk = event.getChunk();
        var objectsInChunk = visualObjectService.getWorldObjects(chunk, simulatorPlayer);
        visualObjectService.removeViewers(Set.of(simulatorPlayer), objectsInChunk);
    }

}
