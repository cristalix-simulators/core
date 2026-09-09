package dev.matswuuu.simulator.chat;

import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.chat.listener.PlayerChatListener;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import ru.cristalix.core.network.Capability;
import ru.cristalix.core.network.ISocketClient;
import ru.cristalix.core.realm.RealmId;

@Slf4j
public class ChatService {

    private final Plugin plugin;

    public ChatService(ISocketClient socketClient, Plugin plugin) {
        this.plugin = plugin;

        socketClient.registerCapabilities(
                Capability.builder()
                        .className(PlayerSendChatMessagePayload.class.getName())
                        .namespace(SimulatorPlugin.NAMESPACE)
                        .notification(true)
                        .build()
        );
        socketClient.registerCapabilities(
                Capability.builder()
                        .className(AlertPayload.class.getName())
                        .namespace(SimulatorPlugin.NAMESPACE)
                        .notification(true)
                        .build()
        );
        socketClient.addListener(PlayerSendChatMessagePayload.class, this::handleChatMessage);
        socketClient.addListener(AlertPayload.class, this::handleAlert);
    }

    public static String formatChatMessage(String playerName, String message) {
        return "<" + playerName + "> " + message;
    }

    public static String formatAlert(String senderName, String message) {
        return "[Alert] <" + senderName + "> " + message;
    }

    private void handleChatMessage(RealmId realmId, PlayerSendChatMessagePayload payload) {
        broadcast(formatChatMessage(payload.getPlayerName(), payload.getMessage()));
        log.debug("Broadcast chat message from {}. realmId={}", payload.getPlayerName(), realmId);
    }

    private void handleAlert(RealmId realmId, AlertPayload payload) {
        broadcast(formatAlert(payload.getSenderName(), payload.getMessage()));
        log.info("Broadcast alert from {}. realmId={}", payload.getSenderName(), realmId);
    }

    private void broadcast(String message) {
        Bukkit.getScheduler().runTask(plugin, () -> Bukkit.broadcastMessage(message));
    }
}
