package dev.matswuuu.simulator.player.hud;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pins what {@code HudService#collect} admits into a HUD snapshot.
 *
 * <p>The snapshot is the previous-value cache that decides whether {@code sim:update-hud} is shipped,
 * so a value it holds is a promise: the next poll can compare against it, and the client can render
 * whatever the diff lets through. A provider that returns {@code null} breaks both halves of that
 * promise, which is why this covers the collected map rather than {@code updateHud} itself - that
 * method needs {@code Bukkit}, {@code MessageService} and a live {@code SimulatorPlayer}, while the
 * filter it applies to every provider's result is this one.
 *
 * <p>{@code SimulatorPlayer} is passed as {@code null} throughout: no provider here reads it. The one
 * path that would is {@code collect}'s {@code RuntimeException} handler, which logs the player id, so
 * a test for provider isolation cannot use this harness - that behaviour arrived with the {@code 3cba0e4}
 * hardening commit and needs a player that survives {@code getId()}.
 */
class HudServiceCollectTest {

    @Test
    void nullResultIsAbsentFromTheSnapshot() {
        Map<String, Function<SimulatorPlayer, ?>> providers = Map.of("location", player -> null);

        Map<String, Object> collected = HudService.collect(providers, null);

        assertFalse(collected.containsKey("location"),
                "a null provider result must not enter the snapshot, because it would be cached as the "
                        + "previous value and compared against with Objects.equals");
        assertTrue(collected.isEmpty());
    }

    /**
     * The invariant the null case exists to protect: no key in a snapshot ever holds {@code null}, so
     * {@code Cache#shouldUpdate} cannot dereference one. A provider that returns {@code null} once is
     * otherwise enough to make {@code updateHud} throw {@code NullPointerException} out of the shared
     * 20-tick poll, which aborts the loop over every remaining player and leaves the cache stale so it
     * repeats indefinitely.
     */
    @Test
    void noCollectedValueIsNull() {
        Map<String, Function<SimulatorPlayer, ?>> providers = new HashMap<>();
        providers.put("money", player -> new BigNumber(100));
        providers.put("rebirth", player -> null);
        providers.put("location", player -> "Overworld");

        Map<String, Object> collected = HudService.collect(providers, null);

        assertEquals(2, collected.size());
        collected.forEach((id, value) -> assertNotNull(value, "snapshot value for " + id + " was null"));
    }

    /**
     * Documents the behaviour {@link #nullResultIsAbsentFromTheSnapshot()} joins: a provider that
     * cannot produce a value this tick contributes no key at all, so the HUD it backs is not sent and
     * the client keeps rendering the last snapshot it successfully received. The keys that did resolve
     * are unaffected - one unresolvable provider must not cost the others their update.
     */
    @Test
    void resolvedValuesSurviveAlongsideAnUnresolvableOne() {
        Map<String, Function<SimulatorPlayer, ?>> providers = new HashMap<>();
        providers.put("location", player -> null);
        providers.put("rebirth", player -> 3);
        providers.put("money", player -> new BigNumber(100));

        Map<String, Object> collected = HudService.collect(providers, null);

        assertEquals(Set.of("rebirth", "money"), collected.keySet());
    }

    /**
     * A value is stored by reference, so what the cache holds is whatever the provider handed over.
     * This test cannot pin that the provider returned a snapshot - that is the provider's contract, not
     * this method's - but it does pin that the value reaches the cache unmodified, so the two
     * BigNumber cases below describe the comparison the cache will actually perform.
     */
    @Test
    void valuesAreStoredUnmodified() {
        BigNumber value = new BigNumber(100);

        Map<String, Object> collected = HudService.collect(Map.of("money", player -> value), null);

        assertSame(value, collected.get("money"));
    }

    /**
     * The regression this whole file exists for, stated on the types that actually reach the cache: two
     * equal numbers built separately are one value, so a poll that returns a fresh-but-equal
     * {@code BigNumber} must compare equal and ship nothing. This holds because
     * {@code BigNumber} overrides {@code equals(Object)} - see {@code BigNumberEqualsTest}. Before that
     * override it compared by reference and re-sent an unchanging HUD value once a second.
     */
    @Test
    void equalNumbersFromSeparatePollsCompareEqual() {
        assertEquals(new BigNumber(100), new BigNumber(100));
        assertNotEquals(new BigNumber(100), new BigNumber(150));
    }

}