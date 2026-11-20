package dev.matswuuu.simulator.player.notification;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.notification.Notification;
import dev.matswuuu.simulator.notification.NotificationElement;
import dev.matswuuu.simulator.util.TimeUtils;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.simple.SimpleAnimation;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.event.HoverEvent;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.function.Consumer;

public class NotificationHistoryElement extends NotificationElement {

    public NotificationHistoryElement(Notification notification,
                                      Consumer<NotificationHistoryElement> onRemove) {
        super(notification);

        Text closeText = new Text("\uE0EC")
                .setTooltip(SimulatorI18n.of(SimulatorI18n.COMMON_DELETE))
                .setPos(new V3(-14, 14))
                .setOriginAndAlign(Relative.TOP_RIGHT);
        closeText.registerEvent(HoverEvent.class, event ->
            SimpleAnimation.playColor(
                    closeText,
                    event.isHover() ? AbstractMenu.TEXT_HOVER : AbstractMenu.TEXT_PRIMARY,
                    Animation.DEFAULT_ANIMATION_SPEED,
                    Animation.DEFAULT_OUT_ANIMATION
            )
        );
        closeText.registerEvent(MouseLeftClickEvent.class, event ->
            SimpleAnimation.playColor(
                    closeText,
                    AbstractMenu.TEXT_HOVER_MUTED,
                    Animation.DEFAULT_ANIMATION_SPEED,
                    Animation.DEFAULT_OUT_ANIMATION
            ).onStop(e -> onRemove.accept(this))
        );

        Text dateText = new Text(SimulatorI18n.of(SimulatorI18n.NOTIFICATION_MSK_DATE,
                TimeUtils.formatMoscowDate(notification.getCreatedAt())))
                .setColor(AbstractMenu.TEXT_HINT);

        layout.setInset(14)
                .addChild(dateText);

        setCarveSize(4);
        setColor(AbstractMenu.BACKGROUND_COLOR);
        setOutlineColor(null);
        setSize(new V3(674, layout.getSizeY()));
        setPos(new V3());
        setOriginAndAlign(Relative.TOP_LEFT);
        addChild(closeText);
    }

}
