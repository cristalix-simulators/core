package dev.matswuuu.simulator.requriement.config;

import jakarta.validation.constraints.Min;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class RebornRequirement extends Requirement {

    @Min(1)
    private int times;

}
