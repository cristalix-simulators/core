package dev.matswuuu.simulator.jackson;

import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.aura.AuraDefinition;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.game.GameObjectDefinitionMixin;
import dev.matswuuu.simulator.game.GameObjectMixin;
import dev.matswuuu.simulator.game.aura.persistent.AuraDocument;
import dev.matswuuu.simulator.game.pet.persistent.PetDocument;
import dev.matswuuu.simulator.lootbox.LootBoxItemDefinition;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.pet.PetDefinition;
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

public final class GameObjectMapper {

    private GameObjectMapper() {
    }

    public static void configure(JsonMapper.Builder builder) {
        builder.addModule(new SimpleModule().setSerializerModifier(new BackingFieldSerializerModifier()));

        builder.addMixIn(GameObject.class, GameObjectMixin.class);
        builder.addMixIn(GameObjectDefinition.class, GameObjectDefinitionMixin.class);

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

                new NamedType(AuraDefinition.class, Aura.TYPE),
                new NamedType(PetDefinition.class, Pet.TYPE),
                new NamedType(LootBoxItemDefinition.class, LootBoxItemDefinition.TYPE),

                new NamedType(FlatStatDocument.class, FlatStat.TYPE),
                new NamedType(PercentStatDocument.class, PercentStat.TYPE),
                new NamedType(AuraDocument.class, Aura.TYPE),
                new NamedType(PetDocument.class, Pet.TYPE)
        );
    }

}