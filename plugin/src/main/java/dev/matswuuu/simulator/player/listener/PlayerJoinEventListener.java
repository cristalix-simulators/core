package dev.matswuuu.simulator.player.listener;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInitializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

@SuppressWarnings({"unchecked", "rawtypes"})
public class PlayerJoinEventListener implements Listener {

    private final SimulatorPlayerInitializer simulatorPlayerInitializer;

    public PlayerJoinEventListener(SimulatorPlayerInitializer<?> simulatorPlayerInitializer) {
        this.simulatorPlayerInitializer = simulatorPlayerInitializer;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        simulatorPlayerInitializer.initializePlayer(simulatorPlayer);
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
