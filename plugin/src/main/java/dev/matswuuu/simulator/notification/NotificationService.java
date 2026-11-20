package dev.matswuuu.simulator.notification;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.GamePlayer;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.color.Color;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.component.vignette.data.Vignette;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import dev.matswuuu.simulator.i18n.SimulatorI18n;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public interface NotificationService {

    AtomicReference<NotificationService> INSTANCE = new AtomicReference<>();

    static void init(NotificationService impl) {
        if (!INSTANCE.compareAndSet(null, impl)) {
            throw new IllegalStateException(
                    "NotificationService is already initialized"
            );
        }
    }

    static String format(String message, Object... args) {
        if (message == null) {
            return null;
        }
        return message.startsWith("i18n") ? SimulatorI18n.of(message, args) : message.formatted(args);
    }

    static void send(GamePlayer gamePlayer, Notification notification) {
        INSTANCE.get()._send(gamePlayer, notification);
    }

    static void send(GamePlayer gamePlayer,
                     String message,
                     Object... args) {
        Notification notification = new Notification();
        notification.setMessage(format(message, args));
        send(gamePlayer, notification);
    }

    /**
     * Sends the notification to every online player.
     */
    static void broadcast(Notification notification) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            GamePlayer gamePlayer = player.getBungeePlayer();
            if (gamePlayer != null) {
                send(gamePlayer, notification);
            }
        }
    }

    static void broadcast(String message, Object... args) {
        Notification notification = new Notification();
        notification.setMessage(format(message, args));
        broadcast(notification);
    }

    static void sendWithVignette(GamePlayer gamePlayer,
                                 Color vignetteColor,
                                 String message,
                                 Object... args) {
        send(gamePlayer, message, args);
        if (gamePlayer.getPlayer() == null) {
            return;
        }

        Vignette vignette = Vignette.builder()
                .color(vignetteColor)
                .build();
        Wada.get().getVignetteHighlighter().show(vignette, gamePlayer.getPlayer());
    }

    static void success(GamePlayer gamePlayer,
                        String message,
                        Object... args) {
        sendWithVignette(gamePlayer, Palette.GREEN_62, message, args);
    }

    static void fail(GamePlayer gamePlayer,
                     String message,
                     Object... args) {
        sendWithVignette(gamePlayer, Palette.RED_62, message, args);
    }

    void _send(GamePlayer player, Notification notification);

}
