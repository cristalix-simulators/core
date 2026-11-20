package dev.matswuuu.simulator.number;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pins that {@link BigNumber#getFormattedWithDots()} renders a value as digits rather than as whatever
 * {@code double} arithmetic happened to leave behind.
 *
 * <p>The reported bug: the amount input showed {@code 14.000000000000004} for what is plainly 14, because
 * the low branch stringified {@code toDouble()} directly. The same path printed {@code 14.0} for a whole
 * number, so an integer carried a fractional tail it does not have.
 *
 * <p>Both come from the same place. Normalization reaches the mantissa by dividing by ten in a loop,
 * so the value {@code toDouble()} rebuilds is a fraction of an ulp off the exact number it was built from -
 * {@code new BigNumber(995).toDouble()} is {@code 994.99999999999989} - and {@code String.valueOf(double)}
 * reports that representation error as extra digits rather than rounding it away. The fix rounds to the
 * precision a {@code double} can actually carry and then drops a zero fraction, so a value only shows digits
 * that mean something.
 */
class BigNumberFormatWithDotsTest {

    /**
     * The exact values from the report. The first is the noise and the second is the trailing zero, and
     * both must come back as the plain integer they are.
     */
    @Test
    void wholeNumbersRenderWithoutAFractionalTail() {
        assertEquals("14", new BigNumber(14.000000000000004).getFormattedWithDots(),
                "representation noise in the low digits must not be printed as a real fraction");
        assertEquals("14", new BigNumber(14).getFormattedWithDots(),
                "an integer must not gain a .0 tail");
        assertEquals("150", new BigNumber(1.5, 2).getFormattedWithDots(),
                "1.5E2 is 150, not 150.0");
    }

    /**
     * The values the normalisation loop actually loses a unit on, taken from the same configured prices the
     * {@code toInt} suite pins. A formatter built on {@code String.valueOf} prints these as
     * {@code 994.9999999999999} and {@code 198.99999999999997}, which is the bug on values production holds
     * rather than a contrived literal.
     */
    @Test
    void valuesLostToNormalisationRoundBackToTheirWholeNumber() {
        assertEquals("995", new BigNumber(995).getFormattedWithDots(),
                "995 normalises a fraction below itself and must still print as 995");
        assertEquals("199", new BigNumber(199).getFormattedWithDots(),
                "199 normalises a fraction below itself and must still print as 199");
        assertEquals("1.000", new BigNumber(999.9999999999998).getFormattedWithDots(),
                "the largest magnitude this branch holds carries the most noise and must still round clean");
    }

    /**
     * A genuine fraction survives, and only the low digits that are representation error are dropped - the
     * rounding must not turn every value into an integer.
     */
    @Test
    void genuineFractionsAreKept() {
        assertEquals("123.456", new BigNumber(123.456).getFormattedWithDots(),
                "a value with a real fraction must keep it");
        assertEquals("0.5", new BigNumber(0.5).getFormattedWithDots(),
                "a value below one has no integer part to dot-group and must keep its fraction");
        assertEquals("-123.456", new BigNumber(-123.456).getFormattedWithDots(),
                "the sign applies to the whole value, fraction included");
        assertEquals("0.0000000001", new BigNumber(1, -10).getFormattedWithDots(),
                "a small value keeps its leading zeros and low-order digits rather than collapsing to zero");
    }

    /**
     * Grouping above the branch boundary is unchanged: three or more tens of thousands are already printed
     * as whole numbers and separated by dots, and the fix must not reach into that path.
     */
    @Test
    void largeValuesAreStillGroupedByDots() {
        assertEquals("1.000", new BigNumber(1000).getFormattedWithDots(),
                "a thousand is grouped from the integer path");
        assertEquals("1.234.567", new BigNumber(1234567).getFormattedWithDots(),
                "a seven digit value is grouped every three digits");
        assertEquals("1.000.000.000.000.000.000", new BigNumber(1, 18).getFormattedWithDots(),
                "a magnitude carried as mantissa/exponent is expanded before grouping");
    }

    /**
     * Zero is the sentinel the other paths special-case, so the low branch must agree that it prints as
     * {@code 0} rather than {@code 0.0} or a blank.
     */
    @Test
    void zeroRendersAsZero() {
        assertEquals("0", new BigNumber(0).getFormattedWithDots(),
                "zero has no fraction to print and no sign");
    }
}
