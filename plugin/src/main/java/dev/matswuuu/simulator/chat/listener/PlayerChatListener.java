package dev.matswuuu.simulator.chat.listener;

import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.chat.PlayerSendChatMessagePayload;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import ru.cristalix.core.network.ISocketClient;

public class PlayerChatListener implements Listener {

    private final ISocketClient socketClient;

    public PlayerChatListener(ISocketClient socketClient) {
        this.socketClient = socketClient;
    }

    @EventHandler
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        event.setCancelled(true);
        Player player = event.getPlayer();
        PlayerSendChatMessagePayload payload = new PlayerSendChatMessagePayload(
                player.getUniqueId(),
                player.getName(),
                event.getMessage()
        );
        socketClient.write(SimulatorPlugin.NAMESPACE, payload);
    }
}
