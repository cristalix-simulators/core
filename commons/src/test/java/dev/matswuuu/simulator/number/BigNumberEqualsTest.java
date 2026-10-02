package dev.matswuuu.simulator.number;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pins the equality contract of {@link BigNumber}.
 *
 * <p>{@code BigNumber} declared {@code equals(BigNumber)} and {@code equals(double)} but never
 * overrode {@code equals(Object)}, so {@code Object#equals} - reference identity - was what every
 * call site actually ran. Two consequences, both load-bearing for
 * {@code dev.matswuuu.simulator.player.hud.HudService}, which diffs a cached HUD value against the
 * fresh one to decide whether to ship {@code sim:update-hud}:
 *
 * <ul>
 *   <li>an equal value rebuilt as a new instance compared <em>unequal</em>, so an unchanging HUD
 *       value was re-sent on every one-second poll;</li>
 *   <li>{@code equals} was unusable as a {@link java.util.HashMap} key: two equal values landed in
 *       two buckets, and {@link BigNumber} was the only numeric type in the codebase for which that
 *       held.</li>
 * </ul>
 *
 * <p>The overloads are kept. {@code equals(double)} is the readable spelling at call sites that hold
 * a primitive, and narrowing it away would churn every comparison in the requirement handlers.
 * Narrowing {@code equals(BigNumber)} away is safe and desirable, because it now resolves to
 * {@code equals(Object)}'s override via the implicit cast - but only because that override exists,
 * which is what these tests assert.
 *
 * <p>Test hygiene: {@link BigNumber#ZERO} is a shared mutable static instance. No test here mutates
 * it; comparisons against it are read-only.
 */
class BigNumberEqualsTest {

    @Test
    void equalValuesInDifferentInstances_areEqual() {
        BigNumber first = new BigNumber(1500);
        BigNumber second = new BigNumber(1500);

        assertEquals(first, second);
    }

    @Test
    void differentValues_areNotEqual() {
        BigNumber smaller = new BigNumber(100);
        BigNumber larger = new BigNumber(150);

        assertNotEquals(smaller, larger);
    }

    /**
     * The mantissa/exponent pair is the whole value, so two numbers built by different routes to the
     * same magnitude must compare equal. {@code normalize} is what makes {@code 1500} and
     * {@code 15 * 10^2} share a representation, so this is the assertion that actually covers the
     * representation rather than the constructor.
     */
    @Test
    void equalValueReachedByScaling_isEqual() {
        BigNumber direct = new BigNumber(1500);
        BigNumber scaled = new BigNumber(15, 2);

        assertEquals(direct, scaled);
        assertEquals(scaled, direct);
    }

    @Test
    void equalValues_shareAHashCode() {
        BigNumber first = new BigNumber(1500);
        BigNumber second = new BigNumber(15, 2);

        assertEquals(first.hashCode(), second.hashCode());
    }

    /**
     * A value type is useless in a hash-based collection without this: the HUD cache keys on nothing
     * today, but {@code BigNumber} already reaches {@link java.util.Set} and {@link Map} elsewhere,
     * and an {@code equals} that disagrees with {@code hashCode} makes those containers silently drop
     * entries.
     */
    @Test
    void equalValuesShareAMapKey() {
        Map<BigNumber, String> byValue = new HashMap<>();
        byValue.put(new BigNumber(1500), "ethereum");

        assertEquals("ethereum", byValue.get(new BigNumber(15, 2)));
        assertNull(byValue.get(new BigNumber(1)));
    }

    @Test
    void isNotEqualToNullOrUnrelatedTypes() {
        BigNumber value = new BigNumber(1500);

        assertNotEquals(value, null);
        assertNotEquals(value, "1500");
    }

    /**
     * The overloads narrow onto the {@code equals(Object)} override rather than shadowing it, so both
     * spellings agree with each other. Without the override these two assertions pass for the wrong
     * reason - identity - and only because each argument is a distinct instance.
     */
    @Test
    void overloadsAgreeWithTheObjectOverride() {
        BigNumber value = new BigNumber(1500);
        BigNumber sameValue = new BigNumber(1500);

        assertEquals(value, (Object) sameValue);
        assertTrue(value.equals((BigNumber) sameValue));
        assertTrue(value.equals(1500d));
        assertFalse(value.equals(1501d));
    }

    /**
     * Pins the mechanism {@code HudService} relies on once a provider hands it a snapshot instead of
     * live game state: the copy must not follow later mutations of the original.
     * {@code ResourcePlayer#addResource} mutates the very {@code BigNumber} a
     * {@code requireResource(..).getValue()} provider returns, so a cached reference into player
     * state silently reads as "unchanged" for the rest of the session.
     */
    @Test
    void copyDoesNotFollowMutationsOfTheOriginal() {
        BigNumber original = new BigNumber(100);
        BigNumber snapshot = original.copy();

        original.add(50);

        assertEquals(100d, snapshot.toDouble());
        assertNotEquals(snapshot, original);
    }

    /**
     * {@code ZERO} is a shared mutable static, and {@code addResource}/{@code subtractResource} guard
     * against going negative by mutating the resource's own value with {@code setMin(ZERO)}. Equality
     * has to read as zero the same way regardless of the exponent {@code normalize} happened to
     * leave behind, or a resource that clamps to zero would look changed every poll.
     */
    @Test
    void zeroIsEqualToZeroOfAnyRepresentation() {
        BigNumber freshZero = new BigNumber(0);

        assertEquals(freshZero, new BigNumber(0));
        assertEquals(BigNumber.ZERO, freshZero);
        assertEquals(freshZero.hashCode(), BigNumber.ZERO.hashCode());
    }

    /**
     * {@code normalize} used to leave a {@code -0.0} mantissa alone, because its guard
     * ({@code mantissa == 0}) is true for negative zero too. One real value then had two
     * representations that {@code compareTo} called equal - it compares {@code Math.abs} - while
     * {@code Object#equals} and {@code Object#hashCode} called them different. A value type whose
     * ordering and equality disagree is what makes a {@code TreeSet} and a {@code HashSet} of the
     * same numbers hold different counts, so the zero representation is pinned to positive here.
     */
    @Test
    void negativeZeroIsTheSameValueAsPositiveZero() {
        BigNumber negativeZero = new BigNumber(-0.0, 0);
        BigNumber positiveZero = new BigNumber(0);

        assertEquals(0d, negativeZero.getMantissa());
        assertEquals(positiveZero, negativeZero);
        assertEquals(negativeZero, positiveZero);
        assertEquals(positiveZero.hashCode(), negativeZero.hashCode());
        assertEquals(0, positiveZero.compareTo(negativeZero));
    }

    /**
     * Equality and ordering must agree in both directions, not just for zero: {@code compareTo} decides
     * on sign first and then on the magnitude pair, so a sign flip is a difference {@code equals} has to
     * see too.
     */
    @Test
    void equalityAgreesWithOrdering() {
        BigNumber positive = new BigNumber(1500);
        BigNumber negative = new BigNumber(-1500);

        assertTrue(positive.compareTo(negative) > 0);
        assertNotEquals(positive, negative);
    }

}