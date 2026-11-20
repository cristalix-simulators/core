package dev.matswuuu.simulator.number;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pins that {@link BigNumber#round()} lands a value on the nearest whole unit.
 *
 * <p>Counts that come off a stat multiplier - ore loot scaled by mineral amount, a doubled drop - land on
 * fractions, and a quantity held as whole ore cannot carry one. The rounding has to happen on the final
 * value, after every multiplier, so the choice lives in one place rather than at each call site.
 */
class BigNumberRoundTest {

    @Test
    void aWholeNumberRoundsToItself() {
        assertEquals(new BigNumber(995), new BigNumber(995).round(),
                "a whole number has nothing to round away");
    }

    @Test
    void aFractionRoundsToTheNearerUnit() {
        assertEquals(new BigNumber(3), new BigNumber(2.6).round(), "2.6 is nearer 3 than 2");
        assertEquals(new BigNumber(2), new BigNumber(2.4).round(), "2.4 is nearer 2 than 3");
    }

    /**
     * Halves break upwards, matching {@link BigNumber#toInt()} and its documented {@code Math.round}
     * direction, so a positive half rounds away from zero and a negative half towards it.
     */
    @Test
    void aHalfRoundsUpwards() {
        assertEquals(new BigNumber(3), new BigNumber(2.5).round(), "a positive half rounds away from zero");
        assertEquals(new BigNumber(-2), new BigNumber(-2.5).round(), "a negative half rounds towards zero");
    }

    /**
     * The constructor reaches the mantissa by dividing by ten in a loop, so a value built from a literal
     * can rebuild a fraction of an ulp under it. Rounding must absorb that noise instead of reading it as a
     * genuine fraction and dropping the unit.
     */
    @Test
    void normalizationNoiseDoesNotDropAUnit() {
        assertEquals(new BigNumber(199), new BigNumber(199).round(),
                "199 normalises below its exact value and must still round back to 199");
        assertEquals(new BigNumber(994), new BigNumber(994).add(1).subtract(1).round(),
                "a value reached by arithmetic rounds the same way as a literal");
    }

    /**
     * Values past the {@code long} range cannot be narrowed through {@code Math.round} without saturating,
     * and they are already whole at double precision, so rounding must leave them alone rather than clamp
     * them to {@code Long.MAX_VALUE}.
     */
    @Test
    void aValueBeyondTheLongRangeIsUnchanged() {
        BigNumber huge = new BigNumber(1, 20);
        assertEquals(huge, huge.round(), "a value far past the long range is already whole and must survive");
    }
}
