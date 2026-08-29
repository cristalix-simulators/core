package dev.matswuuu.simulator.notification;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.color.Color;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.component.vignette.data.Vignette;
import ru.cristalix.core.i18n.I18n;

public class NotificationService {

    private static NotificationService INSTANCE;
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
        INSTANCE.messageService.send(simulatorPlayer.getPlayer(), "sim:show-notif", notification);
    }

    public static void send(SimulatorPlayer simulatorPlayer, String message, Object... args) {
        Notification notification = new Notification();
        notification.setMessage(format(message, args));
        send(simulatorPlayer, notification);
    }

    private static void sendWithVignette(SimulatorPlayer simulatorPlayer,
                                         Color vignetteColor,
                                         String message,
                                         Object... args) {
        send(simulatorPlayer, message, args);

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

}
