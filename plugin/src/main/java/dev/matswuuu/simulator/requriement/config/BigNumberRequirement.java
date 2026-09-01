package dev.matswuuu.simulator.requriement.config;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class BigNumberRequirement extends Requirement {

    private BigNumber value;

}
