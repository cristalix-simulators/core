package dev.matswuuu.simulator.notification;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import ru.cristalix.core.i18n.I18n;

public class NotificationService {

    private static NotificationService INSTANCE;
    private final MessageService messageService;

    public NotificationService(MessageService messageService) {
        INSTANCE = this;
        this.messageService = messageService;
    }

    public static void send(SimulatorPlayer simulatorPlayer, Notification notification) {
        INSTANCE.messageService.send(simulatorPlayer.getPlayer(), "sim:show-notif", notification);
    }

    public static void send(SimulatorPlayer simulatorPlayer, String message, Object... args) {
        Notification notification = new Notification();
        notification.setMessage(message.startsWith("i18n") ? I18n.of(message, args) : message.formatted(args));
        send(simulatorPlayer, notification);
    }

}
