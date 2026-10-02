package dev.matswuuu.simulator.player.hud;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Covers the isolation {@link HudService#collect(Map, SimulatorPlayer)} applies to a provider that throws.
 *
 * <p>{@link HudService#updateHud()} runs from the shared 20-tick poll. Without the isolation, a single
 * provider that throws aborts the whole player loop: no provider's value reaches any player that tick, the
 * offline-player cache cleanup never runs, and Bukkit logs a stack trace once a second indefinitely.
 * {@code QuestHudProvider#snapshot} is the live example — a quest config row with a missing or zero
 * {@code BigNumberRequirement#value} reaches {@code BigNumber#divide}, which throws on a zero divisor.
 *
 * <p>Scope: this covers the per-provider half. The outer loop over online players is not covered, because
 * {@code updateHud()} calls {@code Bukkit.getOnlinePlayers()} and Bukkit is deliberately absent from the
 * {@code plugin} test runtime classpath (see the comment on the log4j dependencies in
 * {@code plugin/build.gradle} for the same reasoning), and this repo has no mocking library and must not
 * gain one. The isolation is structural for that half: {@code collect} catches and returns, so nothing a
 * provider throws can propagate into the caller loop.
 *
 * <p>The {@link TestPlayer} double is hand-rolled rather than mocked, matching the other {@code plugin}
 * tests. Its three abstract methods are never reached from here: {@code collect} reads
 * {@code SimulatorPlayer#getId()} and nothing else, and the inventory/settings the base constructor stores
 * are never dereferenced because the getters are never called.
 */
class HudServiceTest {

    private static final class TestPlayer extends SimulatorPlayer {

        TestPlayer() {
            super(UUID.randomUUID());
        }

        @Override
        public SimulatorPlayerInventory createInventory() {
            return null;
        }

        @Override
        public SimulatorPlayerSettings createSettings() {
            return null;
        }

        @Override
        public SimulatorPlayerDocument<? extends SimulatorPlayer> toDocument() {
            return null;
        }
    }

    /** Registered by key so the assertions are about ids rather than about iteration order. */
    private static Map<String, Function<SimulatorPlayer, ?>> providers() {
        Map<String, Function<SimulatorPlayer, ?>> providers = new LinkedHashMap<>();
        providers.put("first", player -> "first-value");
        providers.put("boom", player -> {
            throw new IllegalStateException("bad quest config row");
        });
        providers.put("last", player -> "last-value");
        return providers;
    }

    @Test
    void aThrowingProvider_doesNotEscapeTheLoop() {
        Map<String, Object> data = HudService.collect(providers(), new TestPlayer());

        assertFalse(data.containsKey("boom"), "the failing provider must be dropped, not recorded");
    }

    @Test
    void aThrowingProvider_doesNotStopTheOtherProviders() {
        Map<String, Object> data = HudService.collect(providers(), new TestPlayer());

        // Both sides of the failure, so this is about the throw not short-circuiting the loop.
        assertEquals("first-value", data.get("first"));
        assertEquals("last-value", data.get("last"));
        assertEquals(2, data.size(), "only the two healthy providers may contribute a value");
    }

    @Test
    void aProviderThatThrowsForOnePlayer_doesNotStopTheNextOne() {
        // Stands in for the player loop in updateHud(), which cannot be driven here: it calls
        // Bukkit.getOnlinePlayers(), and Bukkit is deliberately absent from the plugin test runtime
        // classpath. What the per-provider catch buys is that a failure surfaces as a normal return, so
        // the caller's loop reaches its next player — a transient failure, thrown once and then healthy
        // again, is the case that distinguishes "isolated" from "swallowed after the first throw".
        int[] calls = {0};
        Map<String, Function<SimulatorPlayer, ?>> providers = Map.of("quest-hud", player -> {
            if (calls[0]++ == 0) {
                throw new IllegalStateException("bad quest config row");
            }
            return "payload";
        });

        assertEquals(Map.of(), HudService.collect(providers, new TestPlayer()),
                "the failing player gets no quest HUD, and collect still returns normally");
        assertEquals(Map.of("quest-hud", "payload"), HudService.collect(providers, new TestPlayer()),
                "the next player must still be served");
    }

    @Test
    void healthyProviders_stillProduceACompletePayload() {
        Map<String, Function<SimulatorPlayer, ?>> providers = new LinkedHashMap<>();
        providers.put("hud-info", player -> 42);
        providers.put("quest-hud", player -> "payload");

        assertEquals(Map.of("hud-info", 42, "quest-hud", "payload"),
                HudService.collect(providers, new TestPlayer()));
    }

    @Test
    void anErrorFromAProvider_isNotSwallowed() {
        // Deliberate boundary: the isolation catches RuntimeException, not Error. A provider is user code,
        // and swallowing an Error would hide an OutOfMemoryError or a linkage failure behind a log line.
        Function<SimulatorPlayer, ?> failing = player -> {
            throw new StackOverflowError("unwinding");
        };
        Map<String, Function<SimulatorPlayer, ?>> providers = new LinkedHashMap<>();
        providers.put("boom", failing);

        assertThrows(StackOverflowError.class,
                () -> HudService.collect(providers, new TestPlayer()));
    }
}