package dev.matswuuu.simulator.event.player.listener;

import dev.matswuuu.simulator.event.player.EventPlayer;
import dev.matswuuu.simulator.event.player.EventPlayerInitializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

@SuppressWarnings({"unchecked", "rawtypes"})
public class PlayerJoinEventListener implements Listener {

    private final EventPlayerInitializer eventPlayerInitializer;

    public PlayerJoinEventListener(EventPlayerInitializer<?> eventPlayerInitializer) {
        this.eventPlayerInitializer = eventPlayerInitializer;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        EventPlayer eventPlayer = eventPlayerInitializer.createPlayer(player.getUniqueId());
        player.setBungeePlayer(eventPlayer);
        eventPlayerInitializer.initializePlayer(eventPlayer);
    }

}
