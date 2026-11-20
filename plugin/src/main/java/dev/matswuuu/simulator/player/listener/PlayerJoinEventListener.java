package dev.matswuuu.simulator.player.listener;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInitializer;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.LogInRequirement;
import dev.matswuuu.simulator.requirement.listener.RequirementListener;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerPostJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import ru.cristalix.core.tab.ITabService;

import java.util.Map;

@SuppressWarnings({"unchecked", "rawtypes"})
public class PlayerJoinEventListener implements Listener {

    private final SimulatorPlayerInitializer simulatorPlayerInitializer;
    private final ITabService tabService;
    private final RequirementService requirementService;

    public PlayerJoinEventListener(SimulatorPlayerInitializer<?> simulatorPlayerInitializer,
                                   ITabService tabService,
                                   RequirementService requirementService) {
        this.simulatorPlayerInitializer = simulatorPlayerInitializer;
        this.tabService = tabService;
        this.requirementService = requirementService;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        simulatorPlayerInitializer.initializePlayer(simulatorPlayer);
        requirementService.callListeners(simulatorPlayer, LogInRequirement.class,
                new RequirementListener.Context(Map.of()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerPostJoin(PlayerPostJoinEvent event) {
        Player player = event.getPlayer();
        tabService.update(player);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (simulatorPlayer != null) {
            simulatorPlayerInitializer.destroy(simulatorPlayer);
        }
    }

}
