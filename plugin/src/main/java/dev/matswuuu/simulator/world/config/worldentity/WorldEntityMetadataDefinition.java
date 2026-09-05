package dev.matswuuu.simulator.world.config.worldentity;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public abstract class WorldEntityMetadataDefinition {

    @NotBlank
    private String id;
    @NotBlank
    private String groupName;

}
