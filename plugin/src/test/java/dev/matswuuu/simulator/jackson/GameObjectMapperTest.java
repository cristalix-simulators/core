package dev.matswuuu.simulator.jackson;

import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.player.inventory.SortingStatsResponsePayload;
import dev.matswuuu.simulator.stat.FlatStat;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.stat.StatRangeMixin;
import dev.matswuuu.simulator.stat.config.FlatStatDefinition;
import dev.matswuuu.simulator.stat.config.StatDefinition;
import dev.matswuuu.simulator.random.DoubleRange;
import dev.matswuuu.simulator.stat.range.FlatStatRange;
import dev.matswuuu.simulator.stat.range.PercentStatRange;
import dev.matswuuu.simulator.stat.range.StatRange;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pins that {@link GameObjectMapper} leaves the mapper able to resolve every polymorphic type the
 * game objects and their configs are built from.
 *
 * <p>The reason this exists: {@link ObjectMapperModule} cannot be constructed in a test because it
 * registers Bukkit serializers, so the Bukkit-free half of that setup was moved into
 * {@link GameObjectMapper} to be testable at all. That move is where a registration can be dropped -
 * and a dropped registration fails at runtime, not at compile time. {@link StatRange} is the sharp
 * case: it is abstract, it does not annotate itself, and no {@code NamedType} covers it, so its mixin
 * is the only thing that can resolve it. Without it, reading an {@code aura.yml} or a {@code pet.yml}
 * throws {@code InvalidDefinitionException} and the server does not finish starting; the same gap
 * quietly strips the {@code type} discriminator off the stat ranges sent for client-side sorting,
 * which the client's Gson then rejects with "No field type in ...".
 *
 * <p>These are asserted as behaviour - a document comes back as the right concrete type - rather than
 * as a list of registrations, so the test survives a registration being expressed differently.
 */
class GameObjectMapperTest {

    private static JsonMapper mapper() {
        JsonMapper.Builder builder = JsonMapper.builder();
        GameObjectMapper.configure(builder);
        return builder.build();
    }

    @Test
    void readsAStatRangeSetFromConfig() {
        StatRangeSet set = mapper().readValue("""
                {
                  "count": {"min": 1, "max": 2},
                  "stats": [
                    {"type": "flat", "name": "damage", "value": {"min": 5.0, "max": 15.0}},
                    {"type": "percent", "name": "crit", "value": {"min": 0.0, "max": 0.1}}
                  ]
                }
                """, StatRangeSet.class);

        assertEquals(2, set.getStats().size(), "Both ranges should have been read");
        assertTrue(set.getStats().stream().anyMatch(FlatStatRange.class::isInstance),
                "A flat range must resolve to FlatStatRange, not to the abstract StatRange");
    }

    @Test
    void readsAStatDefinitionFromConfig() {
        StatDefinition definition = mapper().readValue("""
                {"type": "flat", "name": "damage", "displayName": "Урон", "description": "Урон", "defaultValue": 5.0}
                """, StatDefinition.class);

        assertInstanceOf(FlatStatDefinition.class, definition,
                "StatDefinition is abstract too and resolves through its own mixin");
        assertEquals(FlatStat.TYPE, mapper().valueToTree(definition).get("type").asString(),
                "The subtype name has to survive a round trip for the config to be writable");
    }

    @Test
    void sendsAStatRangeSubtypeTheClientCanRebuild() {
        // The client's sorting modal resolves these with Gson against StatRange.REGISTRY, which keys
        // off the same "type" string, so a payload without it fails at the client, not here.
        SortingStatsResponsePayload payload =
                new SortingStatsResponsePayload(new ArrayList<>(List.of(flatRange(), percentRange())));

        String json = mapper().writeValueAsString(payload);

        assertTrue(json.contains("\"type\":\"" + FlatStat.TYPE + "\""),
                "Stat ranges must carry their subtype on the wire: " + json);
    }

    @Test
    void resolvesGameObjectSubtypes() {
        GameObject aura = mapper().readValue("""
                {"type": "aura", "id": "00000000-0000-0000-0000-000000000001", "name": "fire_aura"}
                """, GameObject.class);

        assertInstanceOf(Aura.class, aura, "A game object payload must rebuild as its concrete type");

        GameObject pet = mapper().readValue("""
                {"type": "pet", "id": "00000000-0000-0000-0000-000000000002", "name": "wolf"}
                """, GameObject.class);

        assertInstanceOf(Pet.class, pet, "A game object payload must rebuild as its concrete type");
    }

    @Test
    void resolvesStatSubtypes() {
        Stat stat = mapper().readValue("""
                {"type": "flat", "name": "damage", "value": 5.0}
                """, Stat.class);

        assertInstanceOf(FlatStat.class, stat, "A stat must rebuild as its concrete type");
    }

    private static StatRange<?> flatRange() {
        FlatStatRange range = new FlatStatRange();
        range.setName("damage");
        range.setValue(new DoubleRange(5, 15));
        return range;
    }

    private static StatRange<?> percentRange() {
        PercentStatRange range = new PercentStatRange();
        range.setName("crit");
        range.setValue(new DoubleRange(0, 0.1));
        return range;
    }

}