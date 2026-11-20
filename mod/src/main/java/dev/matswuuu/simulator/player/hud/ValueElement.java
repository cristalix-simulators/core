package dev.matswuuu.simulator.player.hud;

import dev.matswuuu.simulator.number.BigNumber;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.util.TextUtil;

import java.util.function.BiFunction;
import java.util.function.Function;

public interface ValueElement<T> {

    Function<BigNumber, String> NUMBER = BigNumber::getFormatted;
    BiFunction<BigNumber, BigNumber, String> NUMBER_DIFF = (oldNumber, newNumber) -> {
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

    static String format(String valueEmoji, String value) {
        return valueEmoji + " " + TextUtil.getLocalizedText(value);
    }

    String getId();

    T getValue();

    void setValue(T value);

    void updateValue(String value);

    AbstractElement<?> asElement();

}
