package dev.matswuuu.simulator.player.listener;

import dev.matswuuu.message.event.ModLoadedEvent;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInitializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

@SuppressWarnings({"unchecked", "rawtypes"})
public class ModLoadedEventListener implements Listener {

    private final SimulatorPlayerInitializer simulatorPlayerInitializer;

    public ModLoadedEventListener(SimulatorPlayerInitializer<?> simulatorPlayerInitializer) {
        this.simulatorPlayerInitializer = simulatorPlayerInitializer;
    }

    @EventHandler
    public void onEvent(ModLoadedEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        simulatorPlayerInitializer.initializeMods(simulatorPlayer);
    }

}
