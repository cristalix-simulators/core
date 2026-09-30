package dev.matswuuu.simulator.game.resource;

import dev.matswuuu.simulator.number.BigNumber;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pins the balance semantics of {@link ResourcePlayer#addResource(String, BigNumber)} and
 * {@link ResourcePlayer#subtractResource(String, BigNumber)}.
 *
 * <p>Both default methods clamp the mutated balance with {@code existingValue.setMin(BigNumber.ZERO)}.
 * That clamp is only correct if {@link BigNumber#compareTo(BigNumber)} orders zero correctly against
 * fractional values, so any ordering defect in {@code BigNumber} shows up here as silently discarded
 * sub-one credit.
 *
 * <p>Test hygiene: {@link BigNumber#ZERO} is a shared mutable static instance; no test calls a
 * mutating method on it directly.
 */
class ResourcePlayerTest {

    private static final double DELTA = 1e-9;

    /**
     * Minimal in-memory {@link ResourcePlayer}. Every balance lives in a {@link LinkedHashMap} keyed by
     * resource name; {@code GameResource} instances are mutated in place, which is the contract the
     * default methods rely on.
     */
    private static final class MapResourcePlayer implements ResourcePlayer {

        private final Map<String, GameResource> resources = new LinkedHashMap<>();

        @Override
        public Optional<GameResource> getResource(String name) {
            return Optional.ofNullable(resources.get(name));
        }

        @Override
        public GameResource addResource(GameResource resource) {
            if (!resources.containsKey(resource.getName())) {
                resources.put(resource.getName(), resource);
                return resource;
            }
            return addResource(resource.getName(), resource.getValue());
        }

        GameResource seed(String name, double value) {
            GameResource resource = new GameResource();
            resource.setName(name);
            resource.setDisplayName(name);
            resource.setValue(new BigNumber(value));
            resources.put(name, resource);
            return resource;
        }

        double balance(String name) {
            return requireResource(name).getValue().toDouble();
        }
    }

    @Test
    void addFractionalCredit_isNotWiped() {
        MapResourcePlayer player = new MapResourcePlayer();
        player.seed("gold", 0.0);

        player.addResource("gold", 0.25);

        assertEquals(0.25, player.balance("gold"), DELTA, "adding 0.25 to an empty balance must keep 0.25");
    }

    @Test
    void addRepeatedFractional_keepsSubOneTotal() {
        MapResourcePlayer player = new MapResourcePlayer();
        player.seed("gold", 0.0);

        player.addResource("gold", 0.5);
        assertEquals(0.5, player.balance("gold"), DELTA, "the first fractional credit must survive");

        player.addResource("gold", 0.5);
        assertEquals(1.0, player.balance("gold"), DELTA, "two 0.5 credits must total 1.0");
    }

    @Test
    void addFractionalToIntegral_keepsFractionalPart() {
        MapResourcePlayer player = new MapResourcePlayer();
        player.seed("gold", 1.0);

        player.addResource("gold", 0.25);

        assertEquals(1.25, player.balance("gold"), DELTA, "adding 0.25 to 1.0 must yield 1.25");
    }

    @Test
    void addFractionalRemainder_survives() {
        MapResourcePlayer player = new MapResourcePlayer();
        player.seed("gold", 0.3);

        player.addResource("gold", 0.4);

        assertEquals(0.7, player.balance("gold"), DELTA, "adding 0.4 to 0.3 must yield 0.7");
    }

    @Test
    void subtractToZero_keepsFraction() {
        MapResourcePlayer player = new MapResourcePlayer();
        player.seed("gold", 1.0);

        player.subtractResource("gold", 0.25);

        assertEquals(0.75, player.balance("gold"), DELTA, "subtracting 0.25 from 1.0 must yield 0.75");
    }

    @Test
    void subtractIntoNegative_clampsToZero() {
        MapResourcePlayer player = new MapResourcePlayer();
        player.seed("gold", 1.0);

        player.subtractResource("gold", 2.0);

        assertEquals(0.0, player.balance("gold"), DELTA, "over-subtracting must clamp to zero");
    }

    @Test
    void subtractIntoSmallNegative_clampsToZero() {
        MapResourcePlayer player = new MapResourcePlayer();
        player.seed("gold", 0.25);

        player.subtractResource("gold", 0.5);

        assertEquals(0.0, player.balance("gold"), DELTA, "subtracting past zero must clamp to zero");
    }

    @Test
    void addLargeValue_unaffected() {
        MapResourcePlayer player = new MapResourcePlayer();
        player.seed("gold", 0.0);

        player.addResource("gold", 1e30);

        // Relative delta: Math.pow(10, 30) is not exactly representable as a double, so an absolute
        // 1e-9 tolerance is unreachable at this magnitude.
        assertEquals(1e30, player.balance("gold"), 1e30 * DELTA, "adding 1e30 must yield 1e30");
    }

    @Test
    void addResource_returnsSameInstance() {
        MapResourcePlayer player = new MapResourcePlayer();
        GameResource seeded = player.seed("gold", 2.0);

        GameResource result = player.addResource("gold", 3.0);

        assertSame(seeded, result, "addResource must return the same GameResource instance it mutated");
        assertEquals(5.0, result.getValue().toDouble(), DELTA, "the returned instance must reflect the addition");
        assertSame(seeded, player.getResource("gold").orElse(null),
                "the stored resource must be the same instance");
    }

    @Test
    void requireResource_missing_throws() {
        MapResourcePlayer player = new MapResourcePlayer();

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> player.addResource("missing", 1.0));
        assertTrue(thrown.getMessage().contains("missing"),
                "the failure must name the missing resource, but was: " + thrown.getMessage());
    }
}