package dev.matswuuu.simulator.chat.listener;

import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.bot.SendBotNotificationPayload;
import dev.matswuuu.simulator.chat.ChatConstant;
import dev.matswuuu.simulator.chat.ChatService;
import dev.matswuuu.simulator.chat.PlayerSendChatMessagePayload;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.TimeUtils;
import gg.cristalix.wada.component.multichat.event.PlayerMultiChatEvent;
import lombok.extern.slf4j.Slf4j;
import net.md_5.bungee.api.chat.BaseComponent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import ru.cristalix.core.network.ISocketClient;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.realm.RealmId;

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
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        UUID playerId = player.getUniqueId();
        String message = event.getMessage();
        RealmId currentRealmId = realmService.getCurrentRealmInfo().getRealmId();

        Map<String, Object> metadata = Map.of(
                ChatConstant.REALM, currentRealmId.getId(),
                ChatConstant.VIP, simulatorPlayer.isVip()
        );

        var chatPayload = new PlayerSendChatMessagePayload(
                playerId,
                message,
                null,
                metadata,
                null
        );
        socketClient.write(SimulatorPlugin.NAMESPACE, chatPayload);

        chatService.onMessageReceived(chatPayload);
        chatService.formatMessage(chatPayload).thenAccept(v -> {
            if (v.length == 0) {
                return;
            }

            var notificationPayload = new SendBotNotificationPayload(
                    "`%s` `%s` `%s` `%s`".formatted(
                            TimeUtils.formatMoscowDate(System.currentTimeMillis()),
                            SimulatorPlugin.PROFILE,
                            currentRealmId.getRealmName(),
                            BaseComponent.toLegacyText(v)
                                    .replaceAll("§.", "")
                                    .replaceAll("¨[0-9a-fA-F]{6}", "")
                    ),
                    SendBotNotificationPayload.CHAT
            );
            socketClient.write(SimulatorPlugin.NAMESPACE, notificationPayload);
        });
        log.info("{} chat '{}'", playerId, message);
    }

    @EventHandler
    public void onPlayerMultiChat(PlayerMultiChatEvent event) {
        event.setCancelled(true);
    }

}
