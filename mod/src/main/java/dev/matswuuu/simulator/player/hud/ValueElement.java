package dev.matswuuu.simulator.player.hud;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;
import lombok.Getter;
import lombok.Setter;

import java.util.function.BiFunction;
import java.util.function.Function;

public class ValueElement<T> extends CarvedRectangle {

    public static final Function<BigNumber, String> NUMBER = BigNumber::getFormatted;
    public static final BiFunction<BigNumber, BigNumber, String> NUMBER_DIFF = (oldNumber, newNumber) -> {
        if (oldNumber == null) {
            oldNumber = BigNumber.ZERO;
        }
        BigNumber diff = newNumber.subtract(oldNumber);
        if (diff.equals(BigNumber.ZERO)) {
            return null;
        } else {
            String prefix = diff.lessThan(BigNumber.ZERO) ? "" : "+";
            return prefix + NUMBER.apply(diff);
        }
    };

    @Getter
    private final Text text;
    private final String valueEmoji;
    private final boolean resize;
    @Setter
    @Getter
    private T value;

    private ValueElement(String id,
                         String valueEmoji,
                         boolean resize) {
        this.valueEmoji = valueEmoji;
        this.resize = resize;

        this.text = new Text()
                .setOriginAndAlign(Relative.CENTER);

        setId(id);
        setCarveSize(2);
        setColor(AbstractMenu.SURFACE_DIM);
        addChild(text);

        updateValue("0");
    }

    public ValueElement(String id,
                        String valueEmoji,
                        String tooltip,
                        boolean resize) {
        this(id, valueEmoji, resize);
        setTooltip(tooltip, true);
    }

    public ValueElement(String id,
                        String valueEmoji,
                        GameObject gameObject,
                        boolean resize) {
        this(id, valueEmoji, resize);
        Tooltip.add(this, () -> Tooltip.update(gameObject));
    }

    public ValueElement(String id,
                        String valueEmoji,
                        String tooltip) {
        this(id, valueEmoji, tooltip, false);
    }

    public ValueElement(String id,
                        String valueEmoji,
                        GameObject gameObject) {
        this(id, valueEmoji, gameObject, false);
    }

    public String formatValue(String value) {
        return valueEmoji + " " + TextUtil.getLocalizedText(value);
    }

    public void updateValue(String value) {
        text.setValue(formatValue(value));
        if (resize) {
            setSize(new V3(text.getSizeX() + 8 * 2, 32));
        }
    }

}