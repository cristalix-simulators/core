package dev.matswuuu.simulator.requirement.config.world;

import dev.matswuuu.simulator.requirement.config.Requirement;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class TeleportToWorldRequirement extends Requirement {

    public static final String WORLD_NAME = "worldName";

    @NotBlank
    private String worldName;

}
