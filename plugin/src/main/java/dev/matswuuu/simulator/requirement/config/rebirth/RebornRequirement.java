package dev.matswuuu.simulator.requirement.config.rebirth;

import dev.matswuuu.simulator.requirement.config.Requirement;
import jakarta.validation.constraints.Min;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class RebornRequirement extends Requirement {

    @Min(1)
    private int times;

}
