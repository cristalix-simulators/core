package dev.matswuuu.simulator.player.listener;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInitializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerPostJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import ru.cristalix.core.tab.ITabService;

@SuppressWarnings({"unchecked", "rawtypes"})
public class PlayerJoinEventListener implements Listener {

    private final SimulatorPlayerInitializer simulatorPlayerInitializer;
    private final ITabService tabService;

    public PlayerJoinEventListener(SimulatorPlayerInitializer<?> simulatorPlayerInitializer,
                                   ITabService tabService) {
        this.simulatorPlayerInitializer = simulatorPlayerInitializer;
        this.tabService = tabService;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        simulatorPlayerInitializer.initializePlayer(simulatorPlayer);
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
