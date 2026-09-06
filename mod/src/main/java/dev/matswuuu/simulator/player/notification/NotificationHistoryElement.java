package dev.matswuuu.simulator.player.notification;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.notification.Notification;
import dev.matswuuu.simulator.notification.NotificationElement;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.simple.SimpleAnimation;
import gg.cristalix.enginex.color.palette.MinecraftColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.event.HoverEvent;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

public class NotificationHistoryElement extends NotificationElement {

    public NotificationHistoryElement(Notification notification,
                                      Consumer<NotificationHistoryElement> onRemove) {
        super(notification);

        Text closeText = new Text("\uE0EC")
                .setTooltip("Удалить")
                .setPos(new V3(-14, 14))
                .setOriginAndAlign(Relative.TOP_RIGHT);
        closeText.registerEvent(HoverEvent.class, event ->
            SimpleAnimation.playColor(
                    closeText,
                    event.isHover() ? Palette.GRAY_LIGHT : Palette.WHITE,
                    Animation.DEFAULT_ANIMATION_SPEED,
                    Animation.DEFAULT_OUT_ANIMATION
            )
        );
        closeText.registerEvent(MouseLeftClickEvent.class, event ->
            SimpleAnimation.playColor(
                    closeText,
                    Palette.GRAY_LIGHT_28,
                    Animation.DEFAULT_ANIMATION_SPEED,
                    Animation.DEFAULT_OUT_ANIMATION
            ).onStop(e -> onRemove.accept(this))
        );


        ZonedDateTime moscowTime = ZonedDateTime.now(ZoneId.of("Europe/Moscow"));
        Text dateText = new Text(moscowTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + " МСК")
                .setColor(MinecraftColor.MINECRAFT_7);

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
