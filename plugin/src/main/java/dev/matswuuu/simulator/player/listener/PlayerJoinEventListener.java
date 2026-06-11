package dev.matswuuu.simulator.player.listener;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerFactory;
import dev.matswuuu.simulator.player.SimulatorPlayerInitializer;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import ru.cristalix.core.data.event.PlayerDataLoadEvent;
import ru.cristalix.core.database.document.IDocument;
import tools.jackson.databind.ObjectMapper;

@SuppressWarnings({"unchecked", "rawtypes"})
public class PlayerJoinEventListener implements Listener {

    private final SimulatorPlayerInitializer simulatorPlayerInitializer;

    public PlayerJoinEventListener(SimulatorPlayerInitializer<?> simulatorPlayerInitializer) {
        this.simulatorPlayerInitializer = simulatorPlayerInitializer;
    }

    @EventHandler
    public void onEvent(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        simulatorPlayerInitializer.initializePlayer(simulatorPlayer);
    }

}
