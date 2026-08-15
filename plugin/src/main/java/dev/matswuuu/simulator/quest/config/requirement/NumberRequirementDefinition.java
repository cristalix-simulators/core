package dev.matswuuu.simulator.quest.config.requirement;

import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class NumberRequirementDefinition extends QuestRequirementDefinition {

    @NotNull
    private BigNumber required;

}
