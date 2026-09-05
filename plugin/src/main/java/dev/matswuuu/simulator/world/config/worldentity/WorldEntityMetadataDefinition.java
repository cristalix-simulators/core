package dev.matswuuu.simulator.world.config.worldentity;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.matswuuu.simulator.upgrade.config.StatUpgrade;
import dev.matswuuu.simulator.world.NpcWorldEntity;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = NpcMetadataDefinition.class, name = NpcWorldEntity.TYPE)
})
@Data
public abstract class WorldEntityMetadataDefinition {

    @NotBlank
    private String id;

}
