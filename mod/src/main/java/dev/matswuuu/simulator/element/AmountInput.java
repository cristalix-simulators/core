package dev.matswuuu.simulator.element;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.number.BigNumber;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.AnimationClip;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.AbstractCarvedRectangle;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.input.Input;
import gg.cristalix.enginex.element.input.data.TextAlignment;
import gg.cristalix.enginex.event.HoverEvent;
import gg.cristalix.enginex.event.input.MouseLeftReleaseEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.sound.Sound;
import gg.cristalix.enginex.sound.SoundPlayer;
import lombok.Getter;
import lombok.Setter;

public class AmountInput extends Input {

    private final CarvedRectangle leftButton;
    private final CarvedRectangle rightButton;

    @Setter
    private BigNumber min = BigNumber.ZERO;
    @Setter
    private BigNumber max = BigNumber.ZERO;

    @Getter
    private BigNumber amount = BigNumber.ZERO;

    @Setter
    private BigNumber shortFormatStart = new BigNumber(1_000_000);

    public AmountInput() {
        Text leftText = new Text("\uE40C")
                .setRotation(new V3(0, 0, -90))
                .setPos(new V3(2, 0))
                .setOriginAndAlign(Relative.CENTER);
        this.leftButton = new CarvedRectangle()
                .setCarveCorners(true, false, false, true)
                .setSize(new V3(38, 38))
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setOrigin(Relative.RIGHT)
                .setAlign(Relative.LEFT)
                .addChild(leftText);
        leftButton.registerEvent(HoverEvent.class, event -> {
            Animation.stop(genericThis, "interactive");
            Color color = event.isHover() ? AbstractMenu.BACKGROUND_COLOR : AbstractMenu.ACCENT_HOVER;
            leftButton.smoothChangeColor(color, 0.13);
        });
        leftButton.registerEvent(MouseLeftReleaseEvent.class, event -> {
            setText(formatAmount(amount.copy().subtract(1)));
            SoundPlayer.play(Sound.RANDOM_CLICK, 0.6f);
        });

        Text rightText = new Text("\uE40C")
                .setRotation(new V3(0, 0, 90))
                .setPos(new V3(-2, 0))
                .setOriginAndAlign(Relative.CENTER);
        this.rightButton = new CarvedRectangle()
                .setCarveCorners(false, true, true, false)
                .setSize(new V3(38, 38))
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setOrigin(Relative.LEFT)
                .setAlign(Relative.RIGHT)
                .addChild(rightText);
        rightButton.registerEvent(HoverEvent.class, event -> {
            if (Animation.hasAnimation(this, "fail")) return;
            Animation.stop(this, "interactive");
            Color color = event.isHover() ? AbstractMenu.BACKGROUND_COLOR : AbstractMenu.ACCENT_HOVER;
            rightButton.smoothChangeColor(color, 0.13);
        });
        rightButton.registerEvent(MouseLeftReleaseEvent.class, event -> {
            setText(formatAmount(amount.copy().add(1)));
            SoundPlayer.play(Sound.RANDOM_CLICK, 0.6f);
        });

        setTextAlignment(TextAlignment.CENTER);
        setFilter(Input.NUMBERS_FILTER);
        setText(formatAmount(min));
        setSize(new V3(234 - 38 * 2, 38));
        setCarveOutlines(true, false, true, false);
        setCarveSize(0);
        addChild(leftButton, rightButton);
    }

    @Override
    public Input setText(String text) {
        try {
            amount = BigNumber.parseSuffixed(text);
            if (amount.lessThan(min)) {
                playFailAnimation();
                amount = min.copy();
            } else if (amount.greaterThan(max)) {
                playFailAnimation();
                amount = max.copy();
            }
        } catch (NumberFormatException e) {
            playFailAnimation();
            amount = min.copy();
        }
        return super.setText(formatAmount(amount));
    }

    private String formatAmount(BigNumber value) {
        if (value.lessThanOrEqual(shortFormatStart)) {
            return value.getFormattedWithDots();
        }
        return value.getFormatted();
    }

    private <T extends AbstractCarvedRectangle<T>> AnimationClip<?> fadeToFail(T element) {
        Color originalColor = AbstractMenu.DANGER;
        Color originalOutlineColor = Palette.getOutlineColor(originalColor);
        Color failColor = AbstractMenu.DANGER.alpha(originalColor.getAlpha());
        Color failOutlineColor = Palette.getOutlineColor(AbstractMenu.DANGER).alpha(originalOutlineColor.getAlpha());
        return new AnimationClip<>(
                element, "fail", 0.26, Animation.DEFAULT_OUT_ANIMATION,
                (e, progress) -> {
                    e.setColor(originalColor.lerpHSB(failColor, progress));
                    e.setOutlineColor(originalOutlineColor.lerpHSB(failOutlineColor, progress));
                }
        );
    }

    private <T extends AbstractCarvedRectangle<T>> AnimationClip<?> fadeBack(T element) {
        Color originalColor = AbstractMenu.DANGER;
        Color originalOutlineColor = Palette.getOutlineColor(originalColor);
        Color failColor = AbstractMenu.DANGER.alpha(originalColor.getAlpha());
        Color failOutlineColor = Palette.getOutlineColor(AbstractMenu.DANGER).alpha(originalOutlineColor.getAlpha());
        return new AnimationClip<>(
                element, "fail", 0.26, Animation.DEFAULT_OUT_ANIMATION,
                (e, progress) -> {
                    e.setColor(failColor.lerpHSB(originalColor, progress));
                    e.setOutlineColor(failOutlineColor.lerpHSB(originalOutlineColor, progress));
                }
        );
    }

    @Override
    public void playFailAnimation() {
        super.playFailAnimation();
        if (!Animation.hasAnimation(leftButton, "fail")) {
            Animation.play(fadeToFail(leftButton)).playAfter(fadeBack(leftButton));
            Animation.play(fadeToFail(rightButton)).playAfter(fadeBack(rightButton));
        }
    }

}
