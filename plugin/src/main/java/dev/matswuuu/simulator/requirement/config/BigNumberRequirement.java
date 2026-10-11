package dev.matswuuu.simulator.requirement.config;

import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class BigNumberRequirement extends Requirement {

    @NotNull
    private BigNumber value;

}
