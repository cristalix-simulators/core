package dev.matswuuu.simulator.notification;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.color.Color;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.component.vignette.data.Vignette;
import org.bukkit.entity.Player;
import ru.cristalix.core.i18n.I18n;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class NotificationService {

    private static NotificationService INSTANCE;
    private final Cache<UUID, List<Notification>> pendingNotifications = CacheBuilder.newBuilder()
            .expireAfterWrite(1, TimeUnit.MINUTES)
            .build();
    private final MessageService messageService;

    public NotificationService(MessageService messageService) {
        INSTANCE = this;
        this.messageService = messageService;
    }

    public static String format(String message, Object... args) {
        if (message == null) {
            return null;
        }
        return message.startsWith("i18n") ? I18n.of(message, args) : message.formatted(args);
    }

    public static void send(SimulatorPlayer simulatorPlayer, Notification notification) {
        INSTANCE._send(simulatorPlayer, notification);
    }

    public static void send(SimulatorPlayer simulatorPlayer, String message, Object... args) {
        Notification notification = new Notification();
        notification.setMessage(format(message, args));
        send(simulatorPlayer, notification);
    }

    public static void sendWithVignette(SimulatorPlayer simulatorPlayer,
                                        Color vignetteColor,
                                        String message,
                                        Object... args) {
        send(simulatorPlayer, message, args);
        if (simulatorPlayer.getPlayer() == null) {
            return;
        }

        Vignette vignette = Vignette.builder()
                .color(vignetteColor)
                .build();
        Wada.get().getVignetteHighlighter().show(vignette, simulatorPlayer.getPlayer());
    }

    public static void success(SimulatorPlayer simulatorPlayer,
                               String message,
                               Object... args) {
        sendWithVignette(simulatorPlayer, Palette.GREEN_62, message, args);
    }

    public static void fail(SimulatorPlayer simulatorPlayer,
                            String message,
                            Object... args) {
        sendWithVignette(simulatorPlayer, Palette.RED_62, message, args);
    }

    private void _send(SimulatorPlayer simulatorPlayer, Notification notification) {
        Player player = simulatorPlayer.getPlayer();
        if (player == null) {
            UUID playerId = simulatorPlayer.getId();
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

    public void sendPending(SimulatorPlayer simulatorPlayer) {
        UUID playerId = simulatorPlayer.getId();
        List<Notification> pending = pendingNotifications.getIfPresent(playerId);
        if (pending != null) {
            for (Notification notification : pending) {
                send(simulatorPlayer, notification);
            }
        }
    }

}
