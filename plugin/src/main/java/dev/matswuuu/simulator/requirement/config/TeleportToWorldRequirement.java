package dev.matswuuu.simulator.requirement.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class TeleportToWorldRequirement extends Requirement {

    @NotBlank
    private String worldName;

}
