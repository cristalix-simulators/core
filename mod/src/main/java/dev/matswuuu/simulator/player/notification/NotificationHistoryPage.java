package dev.matswuuu.simulator.player.notification;

import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.notification.Notification;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.InventoryPage;
import dev.matswuuu.simulator.player.PageIconElement;
import gg.cristalix.enginex.element.Container;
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

    private static final int BATCH_SIZE = 10;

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

        this.iconElement = new PageIconElement(SimulatorI18n.of(SimulatorI18n.NOTIFICATION_TITLE), this);
        iconElement.getDisplay()
                .setTexture(SimulatorTexture.INVENTORY_NOTIFICATIONS)
                .setSize(new V3(48, 48));

        this.emptyText = new Text(SimulatorI18n.of(SimulatorI18n.NOTIFICATION_EMPTY))
                .setScale(1.36)
                .setOriginAndAlign(Relative.CENTER);

        this.clearAllButton = new Button(SimulatorI18n.of(SimulatorI18n.NOTIFICATION_CLEAR_ALL));

        this.scroll = new LazyVerticalScrollView<>(VerticalLayout.class)
                .setPos(new V3(0, 38 + 10));
        scroll.getHandle()
                .setColor(AbstractMenu.SCROLL_HANDLE);
        scroll.getBar()
                .setColor(AbstractMenu.SCROLL_BAR);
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
            notificationService.clearStoredNotifications();
            reset();
            updateLazyState();
        });

        setLoadingEnabled(false);
        addChild(emptyText, clearAllButton, scroll);
    }

    @Override
    public Container setSize(V3 size) {
        scroll.setSize(new V3(size.getX() - 14, size.getY() - 38 - 10));
        return super.setSize(size);
    }

    private boolean hasMoreData() {
        return notificationsCount > loadedNotificationsCount;
    }

    /**
     * The lazy scroll view only requests the next batch from a scroll event, and
     * {@code tryLoadMore()} bails out while the content is not scrollable yet. A batch
     * that still fits the viewport therefore leaves every remaining notification
     * unreachable, so keep requesting batches until the content overflows the viewport or
     * the stored notifications run out.
     *
     * @param batchNotEmpty whether the last load actually delivered notifications
     */
    private void loadUntilScrollable(boolean batchNotEmpty) {
        if (!batchNotEmpty || !hasMoreData() || scroll.isLoading()) return;
        if (scroll.getLayout().getSize().getY() > scroll.getSize().getY()) return;
        scroll.loadNextBatch();
    }

    private void loadNotifications(int offset) {
        emptyText.setEnabled(false);

        int storedNotificationsCount = notificationService.countStoredNotifications();
        if (offset > 0 && storedNotificationsCount != notificationsCount) {
            reset();
            // Re-arm through the scroll view: reset() drops the loading state, and
            // onBatchReceived() discards everything while it is not loading.
            scroll.manualLoading();
            return;
        }

        notificationsCount = storedNotificationsCount;

        List<Notification> loadedNotifications = notificationService.getStoredNotifications(offset, BATCH_SIZE);
        loadedNotificationsCount = Math.max(loadedNotificationsCount, offset + loadedNotifications.size());

        notifications.addAll(loadedNotifications);
        renderBatch(loadedNotifications);
        loadUntilScrollable(!loadedNotifications.isEmpty());
    }

    private void reset() {
        notifications.clear();
        notificationsCount = 0;
        loadedNotificationsCount = 0;
        scroll.clearChildren();
        scroll.finishLoading();
    }

    /**
     * Appends the elements of a freshly loaded batch. Already rendered elements are kept:
     * {@code onBatchReceived()} snapshots the scroll offset before applying the batch and
     * restores the same pixel offset afterward, so clearing the layout first would make
     * that snapshot read an empty layout and snap the view back to the top on every batch.
     */
    private void renderBatch(List<Notification> batch) {
        List<NotificationHistoryElement> elements = batch.stream()
                .map(this::createElement)
                .collect(Collectors.toList());
        scroll.onBatchReceived(elements);
        updateLazyState();
    }

    private NotificationHistoryElement createElement(Notification notification) {
        Notification copy = notification.copy();
        copy.setMaxWidth(304);
        copy.setEnableProgressLine(false);
        return new NotificationHistoryElement(copy, element -> {
            // The element is already detached, so only the lazy state needs a refresh —
            // rebuilding here would discard the current scroll position.
            scroll.removeChild(element);
            notifications.remove(notification);
            notificationService.removeStoredNotification(notification);
            notificationsCount = notificationService.countStoredNotifications();
            updateLazyState();
        });
    }

    private void updateLazyState() {
        scroll.getLoadingElement().setEnabled(hasMoreData());

        boolean empty = scroll.getChildren(NotificationHistoryElement.class).isEmpty();
        emptyText.setEnabled(empty);
        clearAllButton.setEnabled(!empty);
        scroll.setEnabled(!empty);
    }

    @Override
    public void open() {
        super.open();
        reset();
        scroll.manualLoading();
    }

}
