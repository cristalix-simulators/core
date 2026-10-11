package dev.matswuuu.simulator.player.listener;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerFactory;
import dev.matswuuu.simulator.player.SimulatorPlayerInitializer;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import ru.cristalix.core.data.event.PlayerDataLoadEvent;
import ru.cristalix.core.database.document.IDocument;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@SuppressWarnings({"unchecked", "rawtypes"})
public class PlayerDataLoadEventListener implements Listener {

    private final SimulatorPlayerFactory simulatorPlayerFactory;
    private final SimulatorPlayerInitializer simulatorPlayerInitializer;
    private final ObjectMapper objectMapper;

    public PlayerDataLoadEventListener(SimulatorPlayerFactory<?> simulatorPlayerFactory,
                                       SimulatorPlayerInitializer<?> simulatorPlayerInitializer,
                                       ObjectMapper objectMapper) {
        this.simulatorPlayerFactory = simulatorPlayerFactory;
        this.simulatorPlayerInitializer = simulatorPlayerInitializer;
        this.objectMapper = objectMapper;
    }

    @EventHandler
    public void onEvent(PlayerDataLoadEvent event) {
        Player player = event.getPlayer();

        try {
            SimulatorPlayer simulatorPlayer;
            if (event.isFirstJoin()) {
                simulatorPlayer = simulatorPlayerFactory.createPlayer(player.getUniqueId());
                simulatorPlayerFactory.initializeNewPlayer(simulatorPlayer);
            } else {
                IDocument document = event.getDocument();
                SimulatorPlayerDocument<?> simulatorPlayerDocument =
                        objectMapper.<SimulatorPlayerDocument<?>>convertValue(document.toMap(), simulatorPlayerFactory.getDocumentClass());
                simulatorPlayer = simulatorPlayerDocument.read();
            }

            if (simulatorPlayer == null) {
                player.kickPlayer("Failed to load data");
                return;
            }

            player.setBungeePlayer(simulatorPlayer);
            simulatorPlayerInitializer.initializeData(simulatorPlayer);
        } catch (Exception e) {
            log.error("Failed to load player data", e);
            player.kickPlayer("Failed to load data: " + e.getMessage());
        }
    }

}
