package dev.matswuuu.simulator.world;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.matswuuu.simulator.world.config.worldentity.NpcMetadataDefinition;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = NpcWorldEntity.class, name = NpcWorldEntity.TYPE),
        @JsonSubTypes.Type(value = LootBoxWorldEntity.class, name = LootBoxWorldEntity.TYPE),
})
public abstract class WorldEntityMixin {

}
