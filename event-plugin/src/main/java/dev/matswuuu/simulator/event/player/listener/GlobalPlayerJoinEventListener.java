package dev.matswuuu.simulator.event.player.listener;

import dev.matswuuu.simulator.event.EventArenaMetadata;
import dev.matswuuu.simulator.event.EventPlayerMetadata;
import dev.matswuuu.simulator.event.player.EventPlayer;
import dev.matswuuu.simulator.event.player.EventPlayerInitializer;
import dev.matswuuu.simulator.event.player.GlobalPlayerInitializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.UUID;

public class GlobalPlayerJoinEventListener implements Listener {

    private final GlobalPlayerInitializer globalPlayerInitializer;

    public GlobalPlayerJoinEventListener(GlobalPlayerInitializer globalPlayerInitializer) {
        this.globalPlayerInitializer = globalPlayerInitializer;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        globalPlayerInitializer.initializePlayer(player);
    }

}
