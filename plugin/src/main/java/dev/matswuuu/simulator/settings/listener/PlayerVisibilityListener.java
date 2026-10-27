package dev.matswuuu.simulator.settings.listener;

import dev.matswuuu.simulator.settings.PlayerVisibilityService;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

@Slf4j
public class PlayerVisibilityListener implements Listener {

    private final PlayerVisibilityService visibilityService;

    public PlayerVisibilityListener(PlayerVisibilityService visibilityService) {
        this.visibilityService = visibilityService;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerJoin(PlayerJoinEvent event) {
        visibilityService.handleJoin(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        visibilityService.handleQuit(event.getPlayer());
    }
}
