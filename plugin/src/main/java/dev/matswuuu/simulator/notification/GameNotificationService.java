package dev.matswuuu.simulator.notification;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.GamePlayer;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class GameNotificationService implements NotificationService {

    private final Cache<UUID, List<Notification>> pendingNotifications = CacheBuilder.newBuilder()
            .expireAfterWrite(1, TimeUnit.MINUTES)
            .build();
    private final MessageService messageService;

    public GameNotificationService(MessageService messageService) {
        this.messageService = messageService;
        NotificationService.init(this);
    }

    @Override
    public void _send(GamePlayer gamePlayer, Notification notification) {
        Player player = gamePlayer.getPlayer();
        if (player == null) {
            UUID playerId = gamePlayer.getId();
            List<Notification> pending = pendingNotifications.getIfPresent(playerId);
            if (pending == null) {
                pending = new ArrayList<>();
                pendingNotifications.put(playerId, pending);
            }
            pending.add(notification);
            return;
        }

        messageService.send(player, "sim:show-notif", notification);
    }

    public void sendPending(GamePlayer gamePlayer) {
        UUID playerId = gamePlayer.getId();
        List<Notification> pending = pendingNotifications.getIfPresent(playerId);
        if (pending != null) {
            for (Notification notification : pending) {
                _send(gamePlayer, notification);
            }
        }
    }

}
