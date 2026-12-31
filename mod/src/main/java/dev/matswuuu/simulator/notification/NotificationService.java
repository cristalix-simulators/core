package dev.matswuuu.simulator.notification;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.matswuuu.message.JsonUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.event.component.SocialsUpdateStateEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.util.MathUtil;
import gg.cristalix.enginex.render.context.type.PostOverlay;
import gg.cristalix.enginex.settings.GameSettings;

import gg.cristalix.enginex.util.TextUtil;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class NotificationService implements Bean {

    private static final int MAX_VISIBLE_TOASTS = 6;
    private static final double CONTAINER_WIDTH = 24;
    private static final double CONTAINER_HEIGHT = 60;
    private static final double CONTAINER_Y = 16;
    private static final double TOAST_TARGET_X = -16;
    private static final double TOAST_SPACING = 10;
    private static final double SHOW_DURATION = 0.5;
    private static final double HIDE_DURATION = 0.3;
    private static final double MOVE_DURATION = 0.4;

    private final List<Notification> notificationHistory = new ArrayList<>();

    private Container notificationContainer;
    private double socialOffset;
    private final List<Consumer<Boolean>> visibilityListeners = new CopyOnWriteArrayList<>();
    private volatile boolean notificationsVisible;

    @Override
    public void init() {
        JsonObject data = SimulatorMod.get().getData();
        if (data.has("notificationHistory")) {
            for (JsonElement element : data.getAsJsonArray("notificationHistory")) {
                notificationHistory.add(JsonUtils.GSON.fromJson(element, Notification.class));
            }
        }

        notificationContainer = new Container()
                .setSize(new V3(CONTAINER_WIDTH, CONTAINER_HEIGHT))
                .setOriginAndAlign(Relative.TOP_RIGHT)
                .setPos(new V3(0, CONTAINER_Y))
                .setSkipRenderWhenPlayerListOpen(true);

        MessageService.registerListener(
                Notification.class, "sim:show-notif",
                this::showNotification
        );
        Enginex.registerEvent(GameTickPre.class, event -> {
            updateContainerVisibility();

            long current = System.currentTimeMillis();
            for (NotificationElement notificationElement : notificationContainer.getChildren(NotificationElement.class)) {
                if (current > notificationElement.getRemoveTime()
                        && !Animation.hasAnimation(notificationElement, "hide")) {
                    animateNotificationRemoval(notificationElement);
                }
            }
        });
        notificationContainer.registerEvent(SocialsUpdateStateEvent.class, this::updateSocialsOffset);

        // init() runs on the mod's background load thread, and PostOverlay is main-thread owned:
        // a lazy singleton over a non-volatile field, whose constructor registers a render event.
        Enginex.getMinecraft().execute(() -> PostOverlay.add(notificationContainer));
    }

    @Override
    public void destroy() {
        JsonObject data = SimulatorMod.get().getData();
        JsonArray array = new JsonArray();
        for (Notification notification : notificationHistory) {
            array.add(JsonUtils.GSON.toJsonTree(notification));
        }
        data.add("notificationHistory", array);
    }

    private void updateContainerVisibility() {
        if (notificationContainer == null) {
            return;
        }

        GameSettings settings = Enginex.getGameSettings();
        if (settings.isSocialsMenuOpened()) {
            return;
        }

        boolean visible = settings.isDebugInfoHidden()
                && !settings.isSocialsCategoryOpened()
                && notificationContainer.getEnabledChildrenCount() > 0;

        notificationContainer.setEnabled(visible);
        publishVisibility(visible);
    }

    /**
     * Notifies subscribers only on a change. This runs every game tick, so firing unconditionally
     * would call every listener 20 times a second. A toast is removed from the container only once
     * its hide animation completes, so the signal returns to false once the container is genuinely
     * empty. The signal is the container's enabled state, not pixels actually drawn; the engine's own
     * render gates (F1 via {@code PostOverlay}, the F3 player list via
     * {@code skipRenderWhenPlayerListOpen}) and extra conditions such as the chat screen are outside
     * what this signal observes, so whether to follow them is the subscriber's own business.
     */
    private void publishVisibility(boolean visible) {
        if (visible == notificationsVisible) {
            return;
        }
        notificationsVisible = visible;
        for (Consumer<Boolean> listener : visibilityListeners) {
            listener.accept(visible);
        }
    }

    public void addVisibilityListener(Consumer<Boolean> listener) {
        if (listener == null) {
            throw new IllegalArgumentException("Visibility listener must not be null");
        }
        visibilityListeners.add(listener);
        listener.accept(notificationsVisible);
    }

    private void updateSocialsOffset(SocialsUpdateStateEvent event) {
        socialOffset = event.isMenuOpened() ? event.getOffset() : 0;
        notificationContainer.setPosX(socialOffset);
    }

    public void showNotification(Notification notification) {
        if (notification.getMessage().isEmpty()) {
            return;
        }

        if (notification.isCombineSimilar()) {
            NotificationElement existing = findSimilarNotification(notification.getMessage());
            if (existing != null) {
                existing.incrementRepeatCount();
                String updatedMessage = TextUtil.getLocalizedText(SimulatorI18n.of(
                        SimulatorI18n.NOTIFICATION_REPEATED,
                        notification.getMessage(),
                        existing.getRepeatCount()));
                double previousHeight = existing.getSizeY();
                existing.rebuildWithMessage(updatedMessage);
                if (Double.compare(existing.getSizeY(), previousHeight) != 0) {
                    updateNotificationPositions(false);
                }
                existing.resetRemoveTime();
                return;
            }
        }

        if (notification.isStoreInHistory()) {
            notification.setCreatedAt(System.currentTimeMillis());
            notificationHistory.add(0, notification);
        }

        NotificationElement notificationElement = new NotificationElement(notification);
        notificationContainer.setPosY(notification.getVerticalPosition());
        notificationContainer.addChild(notificationElement);

        animateNotificationAppearance(notificationElement);
        updateNotificationPositions();
    }

    private NotificationElement findSimilarNotification(String message) {
        List<AbstractElement<?>> children = notificationContainer.getChildren();
        for (int i = children.size() - 1; i >= 0; i--) {
            AbstractElement<?> child = children.get(i);
            if (child instanceof NotificationElement) {
                NotificationElement element = (NotificationElement) child;
                if (message.equals(element.getRawMessage())) {
                    return element;
                }
            }
        }
        return null;
    }

    private void animateNotificationAppearance(NotificationElement notificationElement) {
        Animation.stop(notificationElement, "hide");
        double startX = notificationElement.getPos().getX();
        Animation.play(notificationElement, "show", SHOW_DURATION, Animation.DEFAULT_OUT_ANIMATION,
                (element, progress) ->
                        element.setPosX(MathUtil.lerp(startX, TOAST_TARGET_X, progress))
        );
    }

    private void animateNotificationRemoval(NotificationElement notificationElement) {
        if (notificationContainer == null || !notificationContainer.getChildren().contains(notificationElement)) {
            return;
        }
        if (Animation.hasAnimation(notificationElement, "hide")) {
            return;
        }

        Animation.stop(notificationElement, "show");
        Animation.stop(notificationElement, "move");

        double startX = notificationElement.getPos().getX();
        double targetX = notificationElement.getSize().getX() - socialOffset;

        Animation.play(notificationElement, "hide", HIDE_DURATION, Animation.DEFAULT_IN_ANIMATION,
                (element, progress) ->
                        element.setPosX(MathUtil.lerp(startX, targetX, progress))
        ).onComplete(element -> {
            notificationContainer.removeChild(element);
            updateNotificationPositions();
        });
    }

    private void updateNotificationPositions() {
        updateNotificationPositions(true);
    }

    private void updateNotificationPositions(boolean animate) {
        List<AbstractElement<?>> children = new ArrayList<>(notificationContainer.getChildren());
        Collections.reverse(children);

        double nextY = 0;
        for (int index = 0; index < children.size(); index++) {
            if (!(children.get(index) instanceof NotificationElement)) {
                continue;
            }
            NotificationElement notificationElement = (NotificationElement) children.get(index);
            if (index >= MAX_VISIBLE_TOASTS) {
                animateNotificationRemoval(notificationElement);
                continue;
            }

            if (!animate) {
                Animation.stop(notificationElement, "move");
                notificationElement.setPosY(nextY);
            } else if (index > 0) {
                animateNotificationMove(notificationElement, nextY);
            }

            nextY += notificationElement.getSize().getY() + TOAST_SPACING;
        }
    }

    private void animateNotificationMove(NotificationElement notificationElement, double targetY) {
        if (Animation.hasAnimation(notificationElement, "hide")) {
            return;
        }
        double startY = notificationElement.getPos().getY();
        if (startY == targetY) {
            return;
        }
        Animation.play(notificationElement, "move", MOVE_DURATION, Animation.DEFAULT_OUT_ANIMATION,
                (element, progress) ->
                        element.setPosY(MathUtil.lerp(startY, targetY, progress))
        );
    }

    public int countStoredNotifications() {
        return notificationHistory.size();
    }

    public List<Notification> getStoredNotifications(int from, int count) {
        int to = Math.min(from + count, notificationHistory.size());
        return notificationHistory.subList(from, to);
    }

    public boolean removeStoredNotification(Notification notification) {
        return notificationHistory.remove(notification);
    }

    public void clearStoredNotifications() {
        notificationHistory.clear();
    }
}
