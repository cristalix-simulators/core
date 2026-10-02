package dev.matswuuu.simulator.jackson;

import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectMixin;
import dev.matswuuu.simulator.game.aura.persistent.AuraDocument;
import dev.matswuuu.simulator.game.pet.persistent.PetDocument;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.stat.FlatStat;
import dev.matswuuu.simulator.stat.PercentStat;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.stat.StatMixin;
import dev.matswuuu.simulator.stat.StatRangeMixin;
import dev.matswuuu.simulator.stat.config.StatDefinition;
import dev.matswuuu.simulator.stat.config.StatDefinitionMixin;
import dev.matswuuu.simulator.stat.persistent.FlatStatDocument;
import dev.matswuuu.simulator.stat.persistent.PercentStatDocument;
import dev.matswuuu.simulator.stat.range.StatRange;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.jsontype.NamedType;
import tools.jackson.databind.module.SimpleModule;

/**
 * The part of the server's mapper that decides what a game object looks like on the wire.
 *
 * <p>{@link ObjectMapperModule} cannot be exercised from a test: it registers serializers and
 * deserializers for Bukkit types, and Bukkit is deliberately kept off the test runtime classpath. The
 * game-object half has no such dependency, so it lives here instead and both production and the tests
 * go through this one method. That matters beyond convenience - the behaviour that keeps the awakening
 * bonus from being applied twice lives entirely in {@link StoredStatsMixin}, and a test that assembled
 * its own mapper would keep passing if nobody ever registered that mixin.
 *
 * @see StoredStatsMixin
 * @see dev.matswuuu.simulator.game.GameObjectWireFormatTest
 */
public final class GameObjectMapper {

    private GameObjectMapper() {
    }

    public static void configure(JsonMapper.Builder builder) {
        builder.addModule(new SimpleModule().setSerializerModifier(new BackingFieldSerializerModifier()));

        builder.addMixIn(GameObject.class, GameObjectMixin.class);
        builder.addMixIn(Aura.class, StoredStatsMixin.class);
        builder.addMixIn(Pet.class, StoredStatsMixin.class);

        // Stat, StatRange and StatDefinition are all abstract with no self-annotating @JsonTypeInfo and
        // no NamedType covering them, so these three mixins are the only thing that can resolve a
        // subtype. They belong here rather than in ObjectMapperModule because they carry no Bukkit:
        // that makes them testable, and an untested registration is a registration that can be dropped
        // without anything failing until a config is read.
        builder.addMixIn(Stat.class, StatMixin.class);
        builder.addMixIn(StatRange.class, StatRangeMixin.class);
        builder.addMixIn(StatDefinition.class, StatDefinitionMixin.class);

        builder.registerSubtypes(
                new NamedType(Aura.class, Aura.TYPE),
                new NamedType(Pet.class, Pet.TYPE),
                new NamedType(FlatStatDocument.class, FlatStat.TYPE),
                new NamedType(PercentStatDocument.class, PercentStat.TYPE),
                new NamedType(AuraDocument.class, Aura.TYPE),
                new NamedType(PetDocument.class, Pet.TYPE)
        );
    }

}