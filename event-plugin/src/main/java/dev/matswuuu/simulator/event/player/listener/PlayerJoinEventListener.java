package dev.matswuuu.simulator.event.player.listener;

import dev.matswuuu.simulator.event.EventArenaMetadata;
import dev.matswuuu.simulator.event.EventPlayerMetadata;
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

    public PlayerJoinEventListener(EventArenaMetadata eventArenaMetadata,
                                   EventPlayerInitializer<?> playerInitializer) {
        this.eventArenaMetadata = eventArenaMetadata;
        this.playerInitializer = playerInitializer;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        EventPlayerMetadata playerMetadata = eventArenaMetadata.getPlayerMetadata(playerId)
                .orElseGet(() -> {
                    EventPlayerMetadata metadata = playerInitializer.getPlayerMetadata(player);
                    metadata.setBaseFrom(player);
                    eventArenaMetadata.addPlayerMetadata(playerId, metadata);
                    return metadata;
                });

        EventPlayer eventPlayer = playerInitializer.createPlayer(playerId);
        eventPlayer.setMetadata(playerMetadata);
        player.setBungeePlayer(eventPlayer);
        playerInitializer.initializePlayer(eventPlayer);
    }

}
