package dev.matswuuu.simulator.player.notification;

import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.notification.Notification;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.PageIconElement;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.InventoryPage;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.LazyVerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class NotificationHistoryPage extends InventoryPage {

    private static final int BATCH_SIZE = 5;

    private final Text emptyText;
    private final Button clearAllButton;
    private final LazyVerticalScrollView<VerticalLayout> scroll;

    private final NotificationService notificationService;
    private final List<Notification> notifications = new ArrayList<>();
    private int notificationsCount;
    private int loadedNotificationsCount;

    public NotificationHistoryPage(InventoryMenu menu) {
        super(menu);
        this.notificationService = SimulatorMod.get().getBean(NotificationService.class);

        this.iconElement = new PageIconElement(this);
        iconElement.getDisplay()
                .setTexture(SimulatorTexture.INVENTORY_NOTIFICATION)
                .setSize(new V3(48, 48));
        iconElement.setTooltip("Уведомления");

        this.emptyText = new Text("Здесь пока нет уведомлений")
                .setScale(1.36)
                .setOriginAndAlign(Relative.CENTER);

        this.clearAllButton = new Button("Очистить все");

        this.scroll = new LazyVerticalScrollView<>(VerticalLayout.class)
                .setSize(new V3(getSizeX() - 14, getSizeY() - 38 - 10))
                .setPos(new V3(0, 38 + 10));
        scroll.getHandle()
                .setColor(Palette.GREY_62);
        scroll.getBar()
                .setColor(Palette.GREY_DARK_62);
        scroll.getLayout()
                .setSpacing(10);
        scroll.setHasMoreData(() -> {
            boolean has = hasMoreData();
            scroll.getLoadingElement().setEnabled(has);
            return has;
        });
        scroll.setOnLoadMore(() -> loadNotifications(loadedNotificationsCount));
        scroll.manualLoading();

        clearAllButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            scroll.clearChildren();
            notificationService.clearStoredNotifications();
            reset();
            renderNotifications();
        });

        setLoadingEnabled(false);
        addChild(emptyText, clearAllButton, scroll);
    }

    private boolean hasMoreData() {
        return notificationsCount > loadedNotificationsCount;
    }

    private void loadNotifications(int offset) {
        emptyText.setEnabled(false);

        int storedNotificationsCount = notificationService.countStoredNotifications();
        if (offset > 0 && storedNotificationsCount != notificationsCount) {
            reset();
            loadNotifications(0);
            return;
        }

        notificationsCount = storedNotificationsCount;

        List<Notification> loadedNotifications = notificationService.getStoredNotifications(offset, BATCH_SIZE);
        loadedNotificationsCount = Math.max(loadedNotificationsCount, offset + loadedNotifications.size());

        mergeNotifications(loadedNotifications);
        renderNotifications();
    }

    private void reset() {
        notifications.clear();
        notificationsCount = 0;
        loadedNotificationsCount = 0;
    }

    private void mergeNotifications(List<Notification> loadedNotifications) {
        if (loadedNotifications == null || loadedNotifications.isEmpty()) {
            return;
        }

        notifications.addAll(loadedNotifications);
    }

    private void renderNotifications() {
        List<NotificationHistoryElement> elements = notifications.stream()
                .map(notification -> {
                    Notification n = notification.copy();
                    n.setMaxWidth(320);
                    n.setEnableProgressLine(false);
                    return new NotificationHistoryElement(n, element -> {
                        scroll.removeChild(element);
                        notifications.remove(notification);
                        notificationService.removeStoredNotification(notification);
                        notificationsCount = notificationService.countStoredNotifications();
                        renderNotifications();
                    });
                })
                .collect(Collectors.toList());
        scroll.clearChildren().onBatchReceived(elements);
        scroll.getLoadingElement().setEnabled(hasMoreData());

        boolean empty = elements.isEmpty();
        emptyText.setEnabled(empty);
        clearAllButton.setEnabled(!empty);
        scroll.setEnabled(!empty);
    }
}
