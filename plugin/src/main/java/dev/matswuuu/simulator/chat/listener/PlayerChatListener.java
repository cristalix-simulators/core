package dev.matswuuu.simulator.chat.listener;

import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.chat.ChatConstant;
import dev.matswuuu.simulator.chat.ChatService;
import dev.matswuuu.simulator.chat.PlayerSendChatMessagePayload;
import gg.cristalix.wada.component.multichat.event.PlayerMultiChatEvent;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import ru.cristalix.core.network.ISocketClient;
import ru.cristalix.core.realm.IRealmService;

import java.util.Map;
import java.util.UUID;

@Slf4j
public class PlayerChatListener implements Listener {

    private final IRealmService realmService;
    private final ISocketClient socketClient;
    private final ChatService chatService;

    public PlayerChatListener(IRealmService realmService, ISocketClient socketClient, ChatService chatService) {
        this.realmService = realmService;
        this.socketClient = socketClient;
        this.chatService = chatService;
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        event.setCancelled(true);

        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();
        String message = event.getMessage();
        Map<String, Object> metadata = Map.of(
                ChatConstant.REALM, realmService.getCurrentRealmInfo().getRealmId().getId()
        );

        PlayerSendChatMessagePayload chatEvent = new PlayerSendChatMessagePayload(
                playerId,
                message,
                null,
                metadata,
                null
        );
        socketClient.write(SimulatorPlugin.NAMESPACE, chatEvent);
        chatService.onMessageReceived(chatEvent);
        log.info("{} chat '{}'", playerId, message);
    }

    @EventHandler
    public void onPlayerMultiChat(PlayerMultiChatEvent event) {
        event.setCancelled(true);
    }

}
