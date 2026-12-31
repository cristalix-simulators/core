package dev.matswuuu.simulator.event.player.listener;

import dev.matswuuu.simulator.event.EventArenaMetadata;
import dev.matswuuu.simulator.event.EventPlayerMetadata;
import dev.matswuuu.simulator.event.lifecycle.EventLifecycleService;
import dev.matswuuu.simulator.event.player.EventPlayer;
import dev.matswuuu.simulator.event.player.EventPlayerInitializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.UUID;

@SuppressWarnings({"unchecked", "rawtypes"})
public class PlayerJoinEventListener implements Listener {

    private final EventArenaMetadata eventArenaMetadata;
    private final EventPlayerInitializer playerInitializer;
    private final EventLifecycleService lifecycleService;

    public PlayerJoinEventListener(EventArenaMetadata eventArenaMetadata,
                                   EventPlayerInitializer<?> playerInitializer,
                                   EventLifecycleService lifecycleService) {
        this.eventArenaMetadata = eventArenaMetadata;
        this.playerInitializer = playerInitializer;
        this.lifecycleService = lifecycleService;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        EventPlayerMetadata playerMetadata = eventArenaMetadata.getPlayerMetadata(playerId)
                .orElseGet(() -> {
                    EventPlayerMetadata metadata = playerInitializer.getPlayerMetadata(player);
                    eventArenaMetadata.addPlayerMetadata(playerId, metadata);
                    return metadata;
                });

        EventPlayer eventPlayer = playerInitializer.createPlayer(playerId);
        eventPlayer.setMetadata(playerMetadata);
        player.setBungeePlayer(eventPlayer);
        playerInitializer.initializePlayer(eventPlayer);
        lifecycleService.handleLateJoin(player);
    }

}
