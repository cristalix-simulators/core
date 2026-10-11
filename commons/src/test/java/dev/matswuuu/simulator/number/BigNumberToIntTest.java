package dev.matswuuu.simulator.number;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pins that {@link BigNumber#toInt()} is lossless for the whole numbers it narrows.
 *
 * <p>The reported bug: the {@code aura0} loot box is configured at 995 for x5, the case menu quoted 995,
 * and the confirmation modal the player is shown before paying quoted 994 — and billed 994. The price is
 * held as a {@code BigNumber} end to end and narrowed to an {@code int} exactly once, where
 * {@link DonateCurrencyAdapter} registers it as the donate product price that every later screen and the
 * invoice read back. That narrowing was a truncating cast, and it lost the unit.
 *
 * <p>It is lost because {@code normalize()} reaches the mantissa by dividing by ten in a loop, so the
 * value {@code toDouble()} rebuilds is a fraction of an ulp under the integer the constructor was handed:
 * {@code new BigNumber(995).toDouble()} is {@code 994.99999999999989}. {@code (int)} on that is 994.
 * {@code BigNumber#format} reads the same {@code toDouble()} through a {@code DecimalFormat}, which rounds,
 * so the two readers of one value disagreed by a whole unit — which is exactly why the menu was right and
 * the modal was wrong rather than both being wrong together.
 *
 * <p>The prices are the {@code aura0} ones (199 at x1, 597 at x3, 995 at x5) because they are not tidy and
 * do not fail alike: 199 and 995 normalise <em>below</em> their exact value and lose the unit, while 597
 * normalises a hair above it and survived truncation by luck. A suite built on round prices would pass
 * against the broken cast, and a suite built on 597 alone would too.
 */
class BigNumberToIntTest {

    private static final int AURA_PRICE = 199;
    private static final int AURA_PRICE_X3 = 597;
    private static final int AURA_PRICE_X5 = 995;

    /**
     * The reported symptom, asserted as a pairing rather than on either side alone. The bug lived in the
     * gap between two readers of one value, so pinning only the formatted side would still pass while the
     * menu and the modal disagreed, and pinning only the narrowed side would not say which one was wrong.
     * {@link BigNumber#getFormatted()} is the case menu's reader and {@code toInt()} is the modal's.
     */
    @Test
    void narrowingAWholeNumberAgreesWithHowItFormats() {
        int[] prices = {AURA_PRICE, AURA_PRICE_X3, AURA_PRICE_X5};

        for (int price : prices) {
            BigNumber number = new BigNumber(price);

            assertEquals(price, number.toInt(),
                    "toInt() must return the whole number the value was built from, not a truncated " + price);
            assertEquals(number.getFormatted(), String.valueOf(number.toInt()),
                    "the price a menu formats and the price a modal narrows to must be the same number");
        }
    }

    /**
     * Every integer up to a million, rather than the three configured ones. The defect is not a property
     * of 995 specifically but of whether {@code normalize()}'s repeated division happens to land the
     * mantissa a hair under the exact integer, which is roughly a third of all values and not
     * predictable from the price alone — so a chosen set of prices cannot cover it, only bound it.
     */
    @Test
    void everyWholeNumberInRangeNarrowsToItself() {
        for (int price = 0; price <= 1_000_000; price++) {
            assertEquals(price, new BigNumber(price).toInt(),
                    "toInt() must be lossless for " + price + ", which is a whole number");
        }
    }

    /**
     * {@code toInt()} is a narrowing conversion, not a formatter: a value that genuinely carries a fraction
     * has to land on the nearer whole unit rather than being pulled towards zero. Rounding the two
     * directions independently is what keeps it from reading as a floor in one of them — the reason
     * {@link BigNumber#floor()} exists separately, and the reason a fix written as
     * {@code (int) Math.ceil(...)} would pass the whole-number cases above while breaking every fractional
     * one of them.
     */
    @Test
    void aGenuineFractionRoundsToTheNearerUnit() {
        assertEquals(3, new BigNumber(2.6).toInt(), "2.6 is nearer 3 than 2");
        assertEquals(2, new BigNumber(2.4).toInt(), "2.4 is nearer 2 than 3");
        assertEquals(-3, new BigNumber(-2.6).toInt(), "-2.6 is nearer -3 than -2");
        assertEquals(-2, new BigNumber(-2.4).toInt(), "-2.4 is nearer -2 than -3");
    }

    /**
     * {@code Math.round} breaks its ties upwards, so a negative half rounds towards zero. Pinned because
     * that asymmetry is a deliberate consequence of the rounding, not an accident to be tidied away: no
     * price or quantity narrows negative today, and the alternative — a symmetric rule — would be a second
     * thing to reason about for a case nothing reaches.
     */
    @Test
    void aNegativeHalfRoundsTowardsZero() {
        assertEquals(-2, new BigNumber(-2.5).toInt(), "a negative half rounds up, which is towards zero");
        assertEquals(3, new BigNumber(2.5).toInt(), "a positive half rounds up, away from zero");
    }

    /**
     * The saturation the clamping has always provided, kept. Rounding happens after the bounds check, so a
     * value at or just past the {@code int} range still saturates instead of wrapping around to a negative
     * number; a suite that only covered whole in-range values could not tell a saturating cast from a
     * wrapping one.
     */
    @Test
    void valuesBeyondTheIntRangeSaturate() {
        assertEquals(Integer.MAX_VALUE, new BigNumber(Integer.MAX_VALUE).toInt(),
                "Integer.MAX_VALUE itself must survive the narrowing");
        assertEquals(Integer.MAX_VALUE, new BigNumber(Integer.MAX_VALUE + 1d).toInt(),
                "a value above the range must saturate rather than wrap to a negative int");
        assertEquals(Integer.MIN_VALUE, new BigNumber(Integer.MIN_VALUE).toInt(),
                "Integer.MIN_VALUE itself must survive the narrowing");
        assertEquals(Integer.MIN_VALUE, new BigNumber(Integer.MIN_VALUE - 1d).toInt(),
                "a value below the range must saturate rather than wrap to a positive int");
    }

    /**
     * {@code normalize()} is also reached by the arithmetic methods, so a value built by repeated addition
     * has the same obligation as one read straight off a constructor — it is the accumulation path that
     * player balances and progress counters actually travel. Asserted through a sum rather than against a
     * literal so the case is the one production takes.
     */
    @Test
    void aValueBuiltByArithmeticNarrowsTheSameWay() {
        BigNumber accumulated = new BigNumber(0);

        for (int i = 0; i < 995; i++) {
            accumulated.add(1);
        }

        assertEquals(995, accumulated.toInt(),
                "a total reached by repeated addition must narrow to the same number as the literal 995");
    }
}
