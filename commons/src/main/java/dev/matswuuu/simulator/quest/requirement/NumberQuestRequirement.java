package dev.matswuuu.simulator.quest.requirement;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class NumberQuestRequirement extends QuestRequirement {

    private BigNumber required;
    private BigNumber completed;

    @Override
    public boolean isCompleted() {
        return completed.greaterThan(required) || completed.equals(required);
    }

}
