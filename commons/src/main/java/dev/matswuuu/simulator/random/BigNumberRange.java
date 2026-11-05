package dev.matswuuu.simulator.random;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

import java.util.concurrent.ThreadLocalRandom;

@Data
public class BigNumberRange {

    @SerializedName("min")
    private BigNumber min;
    @SerializedName("max")
    private BigNumber max;

    public BigNumberRange(BigNumber min, BigNumber max) {
        this.min = min;
        this.max = max;
    }

    public BigNumberRange() {
        this.min = BigNumber.ZERO;
        this.max = BigNumber.ZERO;
    }

    /**
     * Draws a random whole unit of the range, both bounds included.
     *
     * <p>The draw happens in {@link BigNumber} arithmetic: a uniform fraction of the interval between
     * {@code min} and {@code max} is scaled by a {@code [0, 1)} double and added onto {@code min}, so the
     * mantissa/exponent pair never narrows through a {@code long} or a {@code double} bound the way the
     * sibling ranges do. Rounding to the nearest whole unit is what makes the draw discrete the way
     * {@code IntRange#random()} is, and the final clamp absorbs the constructor's ulp noise - a draw a
     * fraction of an ulp above {@code max} rounds onto it cleanly instead of one unit past.
     */
    public BigNumber random() {
        if (min.equals(max)) return min;
        BigNumber delta = max.subtract(min).multiply(ThreadLocalRandom.current().nextDouble());
        return min.add(delta).round().clamp(min, max);
    }

    public BigNumber normalize(BigNumber value) {
        return value.clamp(min, max);
    }

}
