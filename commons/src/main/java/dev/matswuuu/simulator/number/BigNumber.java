package dev.matswuuu.simulator.number;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import lombok.NonNull;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.Objects;

/**
 * Immutable arbitrary-magnitude number stored as a normalized {@code mantissa * 10^exponent} pair.
 *
 * <p>Every arithmetic operation returns a new instance (or one of its operands when the result is equal
 * to it) and never changes the receiver, so a {@code BigNumber} can be shared freely - between config and
 * player state, across threads, or as {@link #ZERO} - without defensive copies.
 */
@Getter
public final class BigNumber implements Comparable<BigNumber> {

    private static final String[] SUFFIX = {
            "", "K", "M", "B", "T",
            "Qa", "Qi", "Sx", "Sp", "Oc", "No",
            "Dc", "Ud", "Dd", "Td", "Qd",
            "Qn", "SxD", "SpD", "OcD", "NoD"
    };
    private static final DecimalFormat DF = new DecimalFormat("0.##");

    /**
     * Decimal places kept when dot-grouping a value below a thousand.
     *
     * <p>The constructor reaches the mantissa by dividing by ten in a loop, so the value
     * {@code toDouble()} rebuilds is a fraction of an ulp off the number it was built from - at most a few
     * times 1e-13 for the magnitudes this branch sees. Ten decimals sits well above that noise, so the
     * error rounds away and a whole number reads as a whole number, while still leaving room for the
     * genuine fractions a value can carry.
     */
    private static final int DOT_DECIMAL_SCALE = 10;

    public static final BigNumber ZERO = new BigNumber(0);

    @SerializedName("mantissa")
    private final double mantissa;
    @SerializedName("exponent")
    private final long exponent;

    /**
     * Reflective serializers (Gson payloads) instantiate through this constructor and then assign the
     * fields; code builds values through the public constructors or {@link #ZERO}.
     */
    @SuppressWarnings("unused")
    private BigNumber() {
        this(0);
    }

    public BigNumber(double value) {
        this(value, 0);
    }

    /**
     * Normalizes the pair so the mantissa lands in {@code [1, 10)}.
     *
     * <p>Zero is assigned rather than left alone: the guard is also true for -0.0, and keeping it would
     * give one value two representations. That matters because equals compares the mantissa -
     * Double.compare separates -0.0 from +0.0 and Object#hashCode separates them too, while compareTo
     * reports them equal via Math.abs. Canonicalising zero to +0.0 is what keeps equals, hashCode and
     * compareTo telling the same story.
     */
    public BigNumber(double mantissa, long exponent) {
        if (mantissa == 0) {
            this.mantissa = 0;
            this.exponent = 0;
            return;
        }

        while (Math.abs(mantissa) >= 10.0) {
            mantissa /= 10.0;
            exponent++;
        }

        while (Math.abs(mantissa) < 1.0) {
            mantissa *= 10.0;
            exponent--;
        }

        this.mantissa = mantissa;
        this.exponent = exponent;
    }

    public static String format(BigNumber num) {
        if (num == null) return "0";
        if (num.toDouble() == 0) return "0";

        long exp = num.getExponent();
        double man = num.getMantissa();

        long totalExp = exp + (long) Math.floor(Math.log10(Math.abs(man)));
        if (totalExp < 3) {
            return DF.format(num.toDouble());
        }

        int index = (int) (totalExp / 3);
        if (index >= SUFFIX.length) {
            return formatScientific(num);
        }

        double scaled = num.toDouble() / Math.pow(10, index * 3);
        return DF.format(scaled) + SUFFIX[index];
    }

    public static String formatScientific(BigNumber num) {
        return DF.format(num.getMantissa()) + "e" + num.getExponent();
    }

    public static BigNumber parseSuffixed(String input) {
        String trimmed = input.trim();
        String suffix = trimmed.replaceAll("[-\\d.]+", "").toLowerCase();
        if (suffix.isEmpty()) {
            return new BigNumber(Double.parseDouble(trimmed));
        }
        for (int i = 1; i < SUFFIX.length; i++) {
            if (SUFFIX[i].equalsIgnoreCase(suffix)) {
                String numericPart = trimmed.substring(0, trimmed.length() - suffix.length());
                return new BigNumber(Double.parseDouble(numericPart) * Math.pow(10, i * 3));
            }
        }
        throw new NumberFormatException("Unknown suffix: " + suffix);
    }

    public static String formatWithDots(BigNumber num) {
        if (num == null || num.mantissa == 0) {
            return "0";
        }

        boolean negative = num.mantissa < 0;
        double absMantissa = Math.abs(num.mantissa);
        long exponent = num.exponent;

        if (exponent < 3) {
            BigDecimal value = BigDecimal.valueOf(Math.abs(num.toDouble()))
                    .setScale(DOT_DECIMAL_SCALE, RoundingMode.HALF_UP)
                    .stripTrailingZeros();
            String plain = value.toPlainString();
            int dot = plain.indexOf('.');
            String integer = dot == -1 ? plain : plain.substring(0, dot);
            String decimal = dot == -1 ? "" : plain.substring(dot);
            return (negative ? "-" : "") + addDots(integer) + decimal;
        }

        String raw = String.format("%.0f", absMantissa * Math.pow(10, exponent));
        return (negative ? "-" : "") + addDots(raw);
    }

    private static String addDots(String value) {
        StringBuilder result = new StringBuilder();

        int count = 0;
        for (int i = value.length() - 1; i >= 0; i--) {
            result.append(value.charAt(i));
            count++;

            if (count == 3 && i != 0) {
                result.append('.');
                count = 0;
            }
        }

        return result.reverse().toString();
    }

    public BigNumber add(BigNumber other) {
        if (other.mantissa == 0) return this;
        if (this.mantissa == 0) return other;

        long diff = this.exponent - other.exponent;

        // other is too small to matter
        if (diff > 15) return this;

        // this is too small to matter
        if (diff < -15) return other;

        double m1 = this.mantissa;
        double m2 = other.mantissa;
        long exp = this.exponent;

        if (diff > 0) {
            m2 /= Math.pow(10, diff);
        } else if (diff < 0) {
            m1 /= Math.pow(10, -diff);
            exp = other.exponent;
        }

        return new BigNumber(m1 + m2, exp);
    }

    public BigNumber add(double other) {
        return add(new BigNumber(other));
    }

    public BigNumber subtract(BigNumber other) {
        return add(other.negate());
    }

    public BigNumber subtract(double other) {
        return subtract(new BigNumber(other));
    }

    public BigNumber multiply(BigNumber other) {
        return new BigNumber(mantissa * other.mantissa, exponent + other.exponent);
    }

    public BigNumber multiply(double other) {
        return multiply(new BigNumber(other));
    }

    public BigNumber divide(BigNumber other) {
        if (other.mantissa == 0)
            throw new ArithmeticException("Division by zero");

        return new BigNumber(mantissa / other.mantissa, exponent - other.exponent);
    }

    public BigNumber divide(double other) {
        return divide(new BigNumber(other));
    }

    public BigNumber pow(double power) {
        if (mantissa == 0) return this;

        double log10 = Math.log10(mantissa) + exponent;
        double resultLog = log10 * power;

        long resultExponent = (long) Math.floor(resultLog);
        return new BigNumber(Math.pow(10, resultLog - resultExponent), resultExponent);
    }

    public BigNumber exp() {
        if (mantissa == 0) {
            return new BigNumber(1);
        }

        // e^x = 10^(x * log10(e))
        double log10e = Math.log10(Math.E);
        double log10Result = toDouble() * log10e;

        long resultExponent = (long) Math.floor(log10Result);
        double resultMantissa = Math.pow(10, log10Result - resultExponent);

        return new BigNumber(resultMantissa, resultExponent);
    }

    public BigNumber floor() {
        return new BigNumber(Math.floor(toDouble()));
    }

    /**
     * Rounds to the nearest whole unit, halves upwards.
     *
     * <p>The sibling of {@link #floor()} for quantities that have to land on a whole count - ore loot
     * scaled by a stat multiplier can come out fractional, and an inventory cannot carry half an ore.
     * Rounding is half-up in the {@code Math.round} direction {@link #toInt()} documents, so a positive
     * half rounds away from zero and a negative half towards it.
     *
     * <p>Written as {@code floor(x + 0.5)} rather than {@code Math.round} so the result keeps its
     * magnitude: {@code Math.round} narrows through a {@code long} and would saturate a value past that
     * range to {@code Long.MAX_VALUE}, while such a value is already whole at double precision and is
     * returned untouched. The {@code + 0.5} also absorbs the fraction-of-an-ulp shortfall the constructor's
     * repeated division leaves under an exact integer, the same noise {@link #toInt()} rounds away.
     */
    public BigNumber round() {
        if (mantissa == 0) return this;
        return new BigNumber(Math.floor(toDouble() + 0.5));
    }

    public BigNumber negate() {
        return new BigNumber(-mantissa, exponent);
    }

    public double toDouble() {
        return mantissa * Math.pow(10, exponent);
    }

    /**
     * Narrows to {@code int}, rounding to the nearest whole unit rather than truncating.
     *
     * <p>Rounding is what makes this lossless for the whole numbers it is asked to narrow — prices,
     * quantities, progress counters. The constructor reaches the mantissa by dividing by ten in a
     * loop, so the value it rebuilds through {@link #toDouble()} lands a fraction of an ulp off the exact
     * integer it was constructed from: {@code new BigNumber(995).toDouble()} is
     * {@code 994.99999999999989} and {@code new BigNumber(199).toDouble()} is
     * {@code 198.99999999999997}. Truncating reads both as one unit less than the number they are, so a
     * price configured as 995 was registered as 994 and every screen reading it back quoted 994 while the
     * one holding the {@code BigNumber} formatted it as 995.
     *
     * <p>The slack is one-sided the way {@code Math.round} is: it rounds halves towards positive infinity,
     * so a negative fraction rounds away from zero. No caller narrows a negative value, and the
     * representation error is far below the half unit that would make the direction observable.
     *
     * <p>The bounds are checked before rounding, not after, so a value past {@code Integer} range still
     * saturates rather than wrapping — rounding first could carry a value that is one ulp above the
     * maximum over the boundary on its own.
     */
    public int toInt() {
        double value = toDouble();
        if (value > Integer.MAX_VALUE) return Integer.MAX_VALUE;
        if (value < Integer.MIN_VALUE) return Integer.MIN_VALUE;
        return (int) Math.round(value);
    }

    public long toLong() {
        double value = toDouble();
        if (value > Long.MAX_VALUE) return Long.MAX_VALUE;
        if (value < Long.MIN_VALUE) return Long.MIN_VALUE;
        return (long) value;
    }

    public float toFloat() {
        return (float) toDouble();
    }

    /**
     * Returns this value, or {@code min} when this value is below it.
     */
    public BigNumber atLeast(BigNumber min) {
        return lessThan(min) ? min : this;
    }

    /**
     * Returns this value, or {@code max} when this value is above it.
     */
    public BigNumber atMost(BigNumber max) {
        return greaterThan(max) ? max : this;
    }

    public BigNumber clamp(BigNumber min, BigNumber max) {
        if (lessThan(min)) return min;
        if (greaterThan(max)) return max;
        return this;
    }

    /**
     * Orders two numbers by numeric value, comparing {@code exponent} before {@code mantissa} so
     * precision beyond {@code double} range is preserved.
     *
     * <p>The constructor pins the zero sentinel to {@code mantissa = 0, exponent = 0} instead of a
     * magnitude exponent, so zero carries no comparable exponent and must be ranked by sign alone.
     * Ordering by exponent first would sort every positive fraction below zero, and sort a large
     * negative above a small one.
     */
    @Override
    public int compareTo(@NonNull BigNumber other) {
        boolean thisZero = mantissa == 0;
        boolean otherZero = other.mantissa == 0;
        if (thisZero || otherZero) {
            if (thisZero && otherZero) {
                return 0;
            }
            // Zero is only ever decided by the other operand's sign, never by its exponent: it
            // ranks between negatives and positives, so the direction of the pair decides the result.
            if (thisZero) {
                return other.mantissa > 0 ? -1 : 1;
            }
            return mantissa > 0 ? 1 : -1;
        }

        boolean negative = mantissa < 0;
        if (negative != (other.mantissa < 0)) {
            return negative ? -1 : 1;
        }

        int magnitude = exponent != other.exponent
                ? Long.compare(exponent, other.exponent)
                : Double.compare(Math.abs(mantissa), Math.abs(other.mantissa));
        return negative ? -magnitude : magnitude;
    }

    /**
     * Compares the mantissa/exponent pair, which the constructor keeps the single representation of
     * a value, so two numbers built by different routes to the same magnitude are equal.
     *
     * <p>Overriding {@code equals(Object)} is what makes the {@code equals(BigNumber)} overload below
     * resolve here instead of leaving {@code Object#equals} - reference identity - as the method every
     * {@code Object}-typed call site runs. Without it, {@code BigNumber} was the only numeric type in
     * the codebase whose "equal" was "same object": a HUD value rebuilt each poll compared unequal to
     * its predecessor and was re-sent every second, and {@code BigNumber} could not be used as a map
     * key or set element. The overload is kept for the {@code BigNumber}-typed call sites that already
     * read better without a cast.
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof BigNumber)) return false;
        BigNumber number = (BigNumber) other;
        return mantissa == number.mantissa && exponent == number.exponent;
    }

    /**
     * {@code Objects#hash} on the two fields {@link #equals(Object)} compares, so equal values land in
     * the same hash bucket. Declared before {@link #equals(Object)}'s overloads it would shadow nothing
     * - it is a distinct name - but placing it here keeps the equality contract in one block.
     */
    @Override
    public int hashCode() {
        return Objects.hash(mantissa, exponent);
    }

    public boolean equals(BigNumber other) {
        return equals((Object) other);
    }

    public boolean equals(double other) {
        return equals(new BigNumber(other));
    }

    public boolean greaterThan(BigNumber other) {
        return compareTo(other) > 0;
    }

    public boolean greaterThan(double other) {
        return greaterThan(new BigNumber(other));
    }

    public boolean greaterThanOrEqual(BigNumber other) {
        return compareTo(other) >= 0;
    }

    public boolean greaterThanOrEqual(double other) {
        return greaterThanOrEqual(new BigNumber(other));
    }

    public boolean lessThan(BigNumber other) {
        return compareTo(other) < 0;
    }

    public boolean lessThan(double other) {
        return lessThan(new BigNumber(other));
    }

    public boolean lessThanOrEqual(BigNumber other) {
        return compareTo(other) <= 0;
    }

    public boolean lessThanOrEqual(double other) {
        return lessThanOrEqual(new BigNumber(other));
    }

    public String getFormatted() {
        return format(this);
    }

    public String getFormattedWithDots() {
        return formatWithDots(this);
    }

    @Override
    public String toString() {
        if (mantissa == 0) {
            return "0";
        }
        if (exponent < 6) {
            return String.valueOf(toDouble());
        }
        return String.format("%.3fe%d", mantissa, exponent);
    }

}