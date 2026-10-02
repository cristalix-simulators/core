package dev.matswuuu.simulator.game;

import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.jackson.GameObjectMapper;
import dev.matswuuu.simulator.jackson.StoredStatsMixin;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.FlatStat;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pins the JSON an Aura or a Pet puts on the wire, using the same mapper pieces production uses.
 *
 * <p>The server ships inventory pages as raw game objects ({@code RequestLoadItemsPayload.items}), so
 * whatever Jackson emits here is the client's whole view of an item, and the client reads it back
 * into the same {@code Aura}/{@code Pet} classes. Two things follow, and both are easy to break by
 * accident:
 *
 * <ul>
 *   <li>{@link BackingFieldSerializerModifier} keeps only properties with a backing field or an
 *       explicit {@code @JsonProperty}, which is what stops derived accessors such as
 *       {@code getExtraDescription()} - and now {@code getRawStats()} - from reaching the wire. A
 *       second copy of the stat list on the client would be ambiguous.
 *   <li>{@code stats} is the one property where the getter does not return the field, because
 *       {@code getStats()} is the view with the awakening bonus applied. {@link StoredStatsMixin}
 *       pins it to the field, so the client receives the stored value and applies the bonus itself
 *       exactly once. Without that the client would show the bonus squared.
 * </ul>
 *
 * <p>{@link dev.matswuuu.simulator.jackson.ObjectMapperModule} itself cannot be built here: it
 * registers serializers for Bukkit types, and Bukkit is deliberately absent from the test runtime
 * classpath. {@link GameObjectMapper} holds the game-object half of that setup - the serializer
 * modifier, {@link StoredStatsMixin}, the type mixins and the non-Bukkit subtypes - with no Bukkit
 * dependency, and {@link ObjectMapperModule} configures the server mapper through it, so this drives
 * the same wiring production does.
 */
class GameObjectWireFormatTest {

    private static final Set<String> AURA_PROPERTIES = Set.of(
            "type", "id", "name", "displayName", "description", "rarity", "textureDisplay",
            "stats", "selected", "locked", "awakeningTimes", "baseStatUpgradePercent");

    private static final Set<String> PET_PROPERTIES = Set.of(
            "type", "id", "name", "displayName", "description", "rarity", "modelDisplay",
            "stats", "selected", "locked", "awakeningTimes", "baseStatUpgradePercent");

    private static final Set<String> STAT_PROPERTIES = Set.of(
            "type", "name", "displayName", "textureDisplay", "value");

    @Test
    void auraSendsOnlyItsBackedProperties() {
        assertEquals(AURA_PROPERTIES, propertyNames(aura()), "Aura's wire shape changed");
    }

    @Test
    void petSendsOnlyItsBackedProperties() {
        assertEquals(PET_PROPERTIES, propertyNames(pet()), "Pet's wire shape changed");
    }

    @Test
    void derivedAccessorsStayOffTheWire() {
        for (GameObject gameObject : new GameObject[]{aura(), pet()}) {
            Set<String> properties = propertyNames(gameObject);
            String name = gameObject.getClass().getSimpleName();
            assertFalse(properties.contains("rawStats"), name + " leaked getRawStats() onto the wire");
            assertFalse(properties.contains("extraDescription"),
                    name + " leaked getExtraDescription() onto the wire");
            assertFalse(properties.contains("displayStats"),
                    name + " leaked getDisplayStats() onto the wire");
        }
    }

    @Test
    void statsCarryTheSubtypeTheClientDeserializes() {
        JsonNode stat = statNode(pet());

        assertEquals(STAT_PROPERTIES, names(stat), "A Stat's wire shape changed");
        assertEquals(FlatStat.TYPE, stat.get("type").asString(),
                "Without the subtype the client cannot rebuild the stat");
    }

    @Test
    void statsTravelAsTheStoredValueSoTheClientAppliesTheBonusOnce() {
        Aura aura = aura();
        aura.setAwakeningTimes(2);
        aura.setBaseStatUpgradePercent(0.5);

        // Stored 10. The wire must carry that 10, not getStats()'s 10 * 1.5^2 = 22.5: the client
        // stores whatever arrives as its own base and applies the bonus when it renders, so sending
        // the bonus-applied value would show the player 22.5 * 1.5^2 instead of 22.5.
        assertEquals(10, statNode(aura).get("value").asDouble(),
                "The stats property must serialize through the backing field, not getStats()");
    }

    @Test
    void statsAreReadBackAsStored() {
        // The other half of the round trip: whatever the server persisted has to land in the field
        // untouched, or the bonus gets applied to an already-applied value on the next read.
        Aura aura = aura();
        aura.setAwakeningTimes(2);
        aura.setBaseStatUpgradePercent(0.5);

        Aura roundTripped = mapper().convertValue(mapper().valueToTree(aura), Aura.class);

        assertEquals(10, roundTripped.getRawStats().iterator().next().getValue(),
                "Deserialization must restore the stored value, not a derived one");
    }

    @Test
    void anAuraDoesNotAcceptAStatsFieldFromTheWire() throws Exception {
        // getRawStats() must not become a deserialization target: a rawStats field in a payload would
        // otherwise reach the live set through a getter Jackson can treat as a mutator.
        Aura aura = mapper().readValue("""
                {
                  "type": "aura",
                  "id": "00000000-0000-0000-0000-000000000001",
                  "name": "fire_aura",
                  "rawStats": [{"type": "flat", "name": "damage", "value": 9999}]
                }
                """, Aura.class);

        assertTrue(aura.getRawStats().isEmpty(),
                "A rawStats field in a payload must not populate the live stats");
    }

    private static JsonMapper mapper() {
        // The production game-object mapper setup, not a hand-built approximation of it: the mixin
        // that keeps the awakening bonus from being applied twice is registered here, so a test with
        // its own wiring would keep passing if production stopped registering it.
        JsonMapper.Builder builder = JsonMapper.builder();
        GameObjectMapper.configure(builder);
        return builder.build();
    }

    private static Set<String> propertyNames(GameObject gameObject) {
        return names(mapper().valueToTree(gameObject));
    }

    private static JsonNode statNode(GameObject gameObject) {
        return mapper().valueToTree(gameObject).get("stats").get(0);
    }

    private static Set<String> names(JsonNode node) {
        return Set.copyOf(node.propertyNames());
    }

    private static Aura aura() {
        Aura aura = new Aura();
        aura.setName("fire_aura");
        aura.setDisplayName("Огненная аура");
        aura.setRarity(Rarity.EPIC);
        aura.setTextureDisplay(new TextureDisplay());
        aura.setStats(stats());
        return aura;
    }

    private static Pet pet() {
        Pet pet = new Pet();
        pet.setName("wolf");
        pet.setDisplayName("Волк");
        pet.setRarity(Rarity.RARE);
        pet.setStats(stats());
        return pet;
    }

    private static Set<Stat> stats() {
        FlatStat stat = new FlatStat();
        stat.setName("damage");
        stat.setDisplayName("Урон");
        stat.setValue(10);
        Set<Stat> stats = new LinkedHashSet<>();
        stats.add(stat);
        return stats;
    }

}