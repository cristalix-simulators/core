package dev.matswuuu.simulator.settings.listener;

import dev.matswuuu.simulator.settings.PlayerVisibilityService;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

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
}
