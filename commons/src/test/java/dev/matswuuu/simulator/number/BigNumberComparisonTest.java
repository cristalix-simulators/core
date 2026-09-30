package dev.matswuuu.simulator.number;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pins the ordering contract of {@link BigNumber#compareTo(BigNumber)}.
 *
 * <p>{@code normalize()} keeps the invariant {@code value == mantissa * 10^exponent} and
 * {@code 1.0 <= |mantissa| < 10.0} for non-zero values, but forces {@code mantissa = 0,
 * exponent = 0} for zero. A naive "compare exponents first" ordering therefore disagrees with
 * {@code toDouble()} in two directions: a positive fraction sorts below the zero sentinel, and
 * for negatives a larger exponent sorts above a smaller one even though it is a smaller value.
 *
 * <p>Test hygiene: {@link BigNumber#ZERO} is a shared mutable static instance. No test here calls
 * a mutating method on it directly; throwaway copies use {@code new BigNumber(0)}.
 */
class BigNumberComparisonTest {

    @Test
    void positiveFraction_isGreaterThanZero() {
        BigNumber half = new BigNumber(0.5);

        int comparison = half.compareTo(BigNumber.ZERO);

        assertTrue(comparison > 0, "0.5 must be greater than zero, but compareTo(ZERO) returned " + comparison);
        assertTrue(half.greaterThan(BigNumber.ZERO), "0.5 must be greaterThan zero");
        assertTrue(half.greaterThanOrEqual(BigNumber.ZERO), "0.5 must be greaterThanOrEqual zero");
        assertFalse(half.lessThan(BigNumber.ZERO), "0.5 must not be lessThan zero");
        assertFalse(half.lessThanOrEqual(BigNumber.ZERO), "0.5 must not be lessThanOrEqual zero");
    }

    @Test
    void tinyPositive_isGreaterThanZero() {
        BigNumber tiny = new BigNumber(1e-9);

        int comparison = tiny.compareTo(BigNumber.ZERO);

        assertTrue(comparison > 0, "1e-9 must be greater than zero, but compareTo(ZERO) returned " + comparison);
    }

    @Test
    void zero_isLessThanPositiveFraction() {
        BigNumber quarter = new BigNumber(0.25);

        int comparison = BigNumber.ZERO.compareTo(quarter);

        assertTrue(comparison < 0, "zero must be less than 0.25, but compareTo(0.25) returned " + comparison);
        assertTrue(BigNumber.ZERO.lessThan(quarter), "zero must be lessThan 0.25");
        assertTrue(BigNumber.ZERO.lessThanOrEqual(quarter), "zero must be lessThanOrEqual 0.25");
    }

    @Test
    void negativeFraction_isLessThanZero() {
        BigNumber minusHalf = new BigNumber(-0.5);

        int comparison = minusHalf.compareTo(BigNumber.ZERO);

        assertTrue(comparison < 0, "-0.5 must be less than zero, but compareTo(ZERO) returned " + comparison);
        assertTrue(minusHalf.lessThan(BigNumber.ZERO), "-0.5 must be lessThan zero");
        assertTrue(minusHalf.lessThanOrEqual(BigNumber.ZERO), "-0.5 must be lessThanOrEqual zero");

        int reverse = BigNumber.ZERO.compareTo(minusHalf);
        assertTrue(reverse > 0, "zero must be greater than -0.5, but compareTo(-0.5) returned " + reverse);
        assertTrue(BigNumber.ZERO.greaterThan(minusHalf), "zero must be greaterThan -0.5");
    }

    @Test
    void largeNegative_isLessThanSmallNegative() {
        BigNumber largeNegative = new BigNumber(-900000.0);
        BigNumber smallNegative = new BigNumber(-1.0);

        int comparison = largeNegative.compareTo(smallNegative);
        assertTrue(comparison < 0,
                "-900000 must be less than -1, but compareTo(-1) returned " + comparison);

        int reverse = smallNegative.compareTo(largeNegative);
        assertTrue(reverse > 0,
                "-1 must be greater than -900000, but compareTo(-900000) returned " + reverse);

        assertTrue(largeNegative.lessThan(smallNegative), "-900000 must be lessThan -1");
        assertTrue(smallNegative.greaterThan(largeNegative), "-1 must be greaterThan -900000");
    }

    @Test
    void negativesWithSameExponent_compareByMantissa() {
        BigNumber shallow = new BigNumber(-2.5);
        BigNumber deep = new BigNumber(-7.5);

        assertTrue(shallow.compareTo(deep) > 0, "-2.5 must be greater than -7.5");
        assertTrue(deep.compareTo(shallow) < 0, "-7.5 must be less than -2.5");
        assertTrue(shallow.greaterThan(deep), "-2.5 must be greaterThan -7.5");
        assertTrue(deep.lessThan(shallow), "-7.5 must be lessThan -2.5");
    }

    @Test
    void positiveVersusNegative() {
        BigNumber positive = new BigNumber(0.5);
        BigNumber negative = new BigNumber(-0.5);

        assertTrue(positive.compareTo(negative) > 0, "0.5 must be greater than -0.5");
        assertTrue(negative.compareTo(positive) < 0, "-0.5 must be less than 0.5");
        assertTrue(positive.greaterThan(negative), "0.5 must be greaterThan -0.5");
        assertTrue(negative.lessThan(positive), "-0.5 must be lessThan 0.5");
    }

    @Test
    void zero_equalsZero() {
        BigNumber zero = new BigNumber(0);

        assertEquals(0, BigNumber.ZERO.compareTo(zero), "zero must compare equal to zero");
        assertEquals(0, zero.compareTo(BigNumber.ZERO), "zero must compare equal to the ZERO sentinel");
        assertTrue(zero.lessThanOrEqual(BigNumber.ZERO), "zero must be lessThanOrEqual zero");
        assertTrue(zero.greaterThanOrEqual(BigNumber.ZERO), "zero must be greaterThanOrEqual zero");
    }

    @Test
    void reflexive() {
        double[] values = {0, 0.5, -0.5, 1, 1e30, -1e30, 900000, -900000};

        for (double value : values) {
            BigNumber number = new BigNumber(value);
            assertEquals(0, number.compareTo(number), "compareTo must return 0 for itself: " + value);
            assertEquals(0, number.compareTo(new BigNumber(value)),
                    "compareTo must return 0 for an equal representation: " + value);
        }
    }

    @Test
    void totalOrderMatchesDoubles() {
        double[] values = {
                0.0, 0.25, -0.25, 0.5, -0.5, 1.0, -1.0, 2.0,
                10.0, 100.0, -2.0, 1000.0, -1000.0
        };

        List<BigNumber> numbers = new ArrayList<>();
        for (double value : values) {
            numbers.add(new BigNumber(value));
        }
        Collections.shuffle(numbers, new Random(1234L));

        double[] expected = values.clone();
        Arrays.sort(expected);

        Collections.sort(numbers);

        assertEquals(expected.length, numbers.size(), "sort must not drop elements");
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], numbers.get(i).toDouble(), 1e-9,
                    "sorted BigNumber at index " + i + " must equal the ascending double at that index");
        }
    }

    @Test
    void equalRepresentations_compareEqual() {
        BigNumber fromDouble = new BigNumber(500.0);
        BigNumber fromParts = new BigNumber(5.0, 2L);

        assertEquals(0, fromDouble.compareTo(fromParts), "500.0 and 5.0e2 must compare equal");
        assertEquals(0, fromParts.compareTo(fromDouble), "5.0e2 and 500.0 must compare equal");
        assertTrue(fromDouble.equals(fromParts), "500.0 and 5.0e2 share a representation");
        assertTrue(fromDouble.greaterThanOrEqual(fromParts), "equal values must be greaterThanOrEqual");
        assertTrue(fromDouble.lessThanOrEqual(fromParts), "equal values must be lessThanOrEqual");
    }

    @Test
    void beyondDoubleRange_ordersByExponent() {
        BigNumber smallMantissa = new BigNumber(1.0, 400L);
        BigNumber largeMantissa = new BigNumber(9.0, 400L);

        // Both overflow to Infinity through toDouble(), so an implementation that "fixes" ordering
        // by delegating to toDouble() would silently report these as equal.
        assertTrue(Double.isInfinite(smallMantissa.toDouble()),
                "1.0e400 must overflow double so this test guards against toDouble()-based ordering");
        assertTrue(Double.isInfinite(largeMantissa.toDouble()),
                "9.0e400 must overflow double so this test guards against toDouble()-based ordering");

        assertTrue(smallMantissa.compareTo(largeMantissa) < 0, "1.0e400 must be less than 9.0e400");
        assertTrue(largeMantissa.compareTo(smallMantissa) > 0, "9.0e400 must be greater than 1.0e400");

        BigNumber nextOrder = new BigNumber(9.9, 399L);
        assertTrue(smallMantissa.compareTo(nextOrder) > 0, "1.0e400 must be greater than 9.9e399");
        assertTrue(nextOrder.compareTo(smallMantissa) < 0, "9.9e399 must be less than 1.0e400");
    }

    @Test
    void setMin_doesNotWipePositiveFraction() {
        BigNumber value = new BigNumber(0.5);

        value.setMin(BigNumber.ZERO);

        assertEquals(0.5, value.toDouble(), 1e-9, "setMin(ZERO) must not wipe a positive fraction");
    }

    @Test
    void setMin_clampsNegativeFractionToZero() {
        BigNumber value = new BigNumber(-0.5);

        value.setMin(BigNumber.ZERO);

        assertEquals(0.0, value.toDouble(), 1e-9, "setMin(ZERO) must clamp a negative fraction to zero");
    }

    @Test
    void setMin_clampsLargeNegativeToZero() {
        BigNumber value = new BigNumber(-900000.0);

        value.setMin(BigNumber.ZERO);

        assertEquals(0.0, value.toDouble(), 1e-9, "setMin(ZERO) must clamp a large negative to zero");
    }

    @Test
    void setMax_keepsValueBelowMax() {
        BigNumber value = new BigNumber(0.5);

        value.setMax(new BigNumber(10.0));

        assertEquals(0.5, value.toDouble(), 1e-9, "setMax must keep a value below the maximum");
    }

    @Test
    void setClamped_clampsBothDirections() {
        BigNumber tooSmall = new BigNumber(0.5);
        tooSmall.setClamped(new BigNumber(1.0), new BigNumber(10.0));
        assertEquals(1.0, tooSmall.toDouble(), 1e-9, "setClamped must raise a value below the minimum");

        BigNumber tooLarge = new BigNumber(50.0);
        tooLarge.setClamped(new BigNumber(1.0), new BigNumber(10.0));
        assertEquals(10.0, tooLarge.toDouble(), 1e-9, "setClamped must lower a value above the maximum");

        BigNumber inRange = new BigNumber(5.0);
        inRange.setClamped(new BigNumber(1.0), new BigNumber(10.0));
        assertEquals(5.0, inRange.toDouble(), 1e-9, "setClamped must leave an in-range value untouched");
    }
}