package dev.matswuuu.simulator.event.notification;

import dev.matswuuu.simulator.notification.Notification;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.GamePlayer;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.Humanizer;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.alert.data.ToastMessage;

public class EventNotificationService implements NotificationService {

    public EventNotificationService() {
        NotificationService.init(this);
    }

    @Override
    public void _send(GamePlayer gamePlayer, Notification notification) {
        ToastMessage toastMessage = ToastMessage.builder()
                .message(notification.getMessage())
                .duration(notification.getDuration())
                .verticalPosition(notification.getVerticalPosition())
                .maxWidth(notification.getMaxWidth())
                .enableProgressLine(notification.isEnableProgressLine())
                .stackable(notification.isCombineSimilar())
                .build();
        Wada.get().getAlertManager().sendToastMessage(toastMessage, gamePlayer.getPlayer());
    }

}
