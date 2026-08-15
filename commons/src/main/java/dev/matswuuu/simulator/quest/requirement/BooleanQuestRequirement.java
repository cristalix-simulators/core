package dev.matswuuu.simulator.quest.requirement;

import lombok.*;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class BooleanQuestRequirement extends QuestRequirement {

    private boolean completed;

    @Override
    public boolean isCompleted() {
        return completed;
    }

}
