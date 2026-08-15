package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.quest.requirement.QuestRequirement;
import lombok.Data;

import java.util.List;

@Data
public class QuestData {

    private String id;
    private List<QuestRequirement> requirements;

    public boolean isCompleted() {
        return getRequirements().stream().allMatch(QuestRequirement::isCompleted);
    }

}
