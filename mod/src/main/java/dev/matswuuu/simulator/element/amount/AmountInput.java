package dev.matswuuu.simulator.element.amount;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.AnimationClip;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.AbstractCarvedRectangle;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.input.Input;
import gg.cristalix.enginex.element.input.data.TextAlignment;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.event.FocusedEvent;
import gg.cristalix.enginex.event.HoverEvent;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.input.MouseLeftReleaseEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.sound.Sound;
import gg.cristalix.enginex.sound.SoundPlayer;
import lombok.Getter;
import lombok.Setter;
import org.lwjgl.input.Keyboard;

import java.util.function.Consumer;

public class AmountInput extends AbstractElement<AmountInput> {

    private final AmountField input;
    private final Button decreaseButton;
    private final Button increaseButton;
    private final Button maxAmountButton;
    private final Button resetButton;

    @Setter
    private BigNumber min = BigNumber.ZERO;
    @Setter
    private BigNumber max = BigNumber.ZERO;
    @Setter
    private BigNumber step = new BigNumber(1);
    @Setter
    private BigNumber ctrlStep = new BigNumber(5);
    @Setter
    private BigNumber shiftStep = new BigNumber(10);
    @Setter
    private BigNumber shortFormatStart = new BigNumber(1_000_000);

    @Setter
    private Consumer<BigNumber> changeListener;

    @Getter
    private BigNumber amount = BigNumber.ZERO;

    public AmountInput() {
        this.input = new AmountField();
        input.setTextAlignment(TextAlignment.CENTER)
                .setFilter(Input.NUMBERS_FILTER)
                .setCarveOutlines(true, false, true, false)
                .setCarveSize(0);

        Text decreaseText = new Text("\uE40C")
                .setRotation(new V3(0, 0, -90))
                .setPos(new V3(2, 0))
                .setOriginAndAlign(Relative.CENTER);
        this.decreaseButton = new Button()
                .setButtonColorInstant(AbstractMenu.NEUTRAL_BUTTON)
                .setCarveCorners(true, false, false, true)
                .setSize(new V3(38, 38))
                .setOrigin(Relative.RIGHT)
                .setAlign(Relative.LEFT)
                .addChild(decreaseText);
        decreaseButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            applyAmount(amount.subtract(selectStep()), true);
        });

        Text increaseText = new Text("\uE40C")
                .setRotation(new V3(0, 0, 90))
                .setPos(new V3(-2, 0))
                .setOriginAndAlign(Relative.CENTER);
        this.increaseButton = new Button()
                .setButtonColorInstant(AbstractMenu.NEUTRAL_BUTTON)
                .setCarveCorners(false, true, true, false)
                .setSize(new V3(38, 38))
                .setOrigin(Relative.LEFT)
                .setAlign(Relative.RIGHT)
                .addChild(increaseText);
        increaseButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            applyAmount(amount.add(selectStep()), true);
        });

        this.maxAmountButton = new Button("MAX")
                .setButtonColorInstant(AbstractMenu.PRIMARY_BUTTON)
                .setTooltip(SimulatorI18n.of(SimulatorI18n.AMOUNT_MAX_TOOLTIP));
        maxAmountButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            applyAmount(upperBound(), false);
        });
        this.resetButton = new Button()
                .setButtonColorInstant(AbstractMenu.DANGER_BUTTON)
                .setSize(new V3(38, 38))
                .setTooltip(SimulatorI18n.of(SimulatorI18n.AMOUNT_CLEAR_TOOLTIP));
        resetButton.getTextElement()
                .setValue("\uE3F8")
                .setPos(new V3(2, 0));
        resetButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            applyAmount(min, false);
        });

        HorizontalLayout inputLayout = new HorizontalLayout()
                .addChild(decreaseButton, input, increaseButton);

        HorizontalLayout buttonLayout = new HorizontalLayout()
                .setSpacing(8)
                .setOriginAndAlign(Relative.RIGHT)
                .addChild(maxAmountButton, resetButton);

        input.display(formatAmount(amount));
        addChild(inputLayout, buttonLayout);
    }

    @Override
    public AmountInput setSize(V3 size) {
        V3 inputSize = size.subtractX(decreaseButton.getSizeX())
                .subtractX(increaseButton.getSizeX())
                .subtractX(10 + maxAmountButton.getSizeX())
                .subtractX(8 + resetButton.getSizeX());
        input.setSize(inputSize);

        return super.setSize(size);
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {

    }

    private BigNumber selectStep() {
        if (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL)) {
            return ctrlStep;
        }
        if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
            return shiftStep;
        }
        return step;
    }

    private String formatAmount(BigNumber value) {
        if (value.lessThanOrEqual(shortFormatStart)) {
            return value.getFormattedWithDots();
        }
        return value.getFormatted();
    }

    private <T extends AbstractCarvedRectangle<T>> AnimationClip<?> fail(T element, boolean direction) {
        Color originalColor = AbstractMenu.BACKGROUND_COLOR;
        Color originalOutlineColor = Palette.getOutlineColor(originalColor);
        Color failColor = AbstractMenu.DANGER.alpha(originalColor.getAlpha());
        Color failOutlineColor = Palette.getOutlineColor(AbstractMenu.DANGER).alpha(originalOutlineColor.getAlpha());
        return new AnimationClip<>(
                element, "fail", 0.26, Animation.DEFAULT_OUT_ANIMATION,
                (e, progress) -> {
                    e.setColor(direction
                            ? originalColor.lerpHSB(failColor, progress)
                            : failColor.lerpHSB(originalColor, progress)
                    );
                    e.setOutlineColor(direction
                            ? originalOutlineColor.lerpHSB(failOutlineColor, progress)
                            : failOutlineColor.lerpHSB(originalOutlineColor, progress)
                    );
                }
        );
    }

    public void setAmount(BigNumber amount) {
        applyAmount(amount, false);
    }

    private void applyAmount(BigNumber value, boolean failOnClamp) {
        BigNumber clamped = clamp(value);
        if (failOnClamp && !clamped.equals(value)) {
            input.playFailAnimation();
        }
        amount = clamped;
        input.display(formatAmount(amount));
        notifyChange();
    }

    private BigNumber clamp(BigNumber value) {
        if (value.lessThan(min)) {
            return min;
        }
        BigNumber upper = upperBound();
        if (value.greaterThan(upper)) {
            return upper;
        }
        return value;
    }

    private BigNumber upperBound() {
        return max.lessThan(min) ? min : max;
    }

    private static BigNumber parseAmount(String text) {
        String trimmed = text.trim();
        if (trimmed.matches("[\\d.]+")) {
            // Dots without a suffix are thousands separators from getFormattedWithDots
            trimmed = trimmed.replace(".", "");
        }
        return BigNumber.parseSuffixed(trimmed).round();
    }

    private void notifyChange() {
        if (changeListener != null) {
            changeListener.accept(amount);
        }
    }

    private final class AmountField extends Input {

        private void display(String text) {
            super.setText(text);
        }

        @Override
        public Input setText(String text) {
            Input result = super.setText(text);
            if (isFocused()) {
                try {
                    amount = clamp(parseAmount(text));
                    notifyChange();
                } catch (NumberFormatException ignored) {
                }
            } else {
                commit(text);
            }
            return result;
        }

        @Override
        protected void onFocusChanged(FocusedEvent event) {
            super.onFocusChanged(event);
            if (event.isFocused()) {
                display(amount.round().getFormattedWithDots().replace(".", ""));
            } else {
                commit(getText());
            }
        }

        private void commit(String text) {
            BigNumber parsed;
            try {
                parsed = parseAmount(text);
            } catch (NumberFormatException e) {
                playFailAnimation();
                applyAmount(min, false);
                return;
            }
            applyAmount(parsed, true);
        }

        @Override
        public void playFailAnimation() {
            super.playFailAnimation();
            if (!Animation.hasAnimation(decreaseButton, "fail")) {
                Animation.play(fail(decreaseButton, true)).playAfter(fail(decreaseButton, false));
                Animation.play(fail(increaseButton, true)).playAfter(fail(increaseButton, false));
            }
        }

    }

}
