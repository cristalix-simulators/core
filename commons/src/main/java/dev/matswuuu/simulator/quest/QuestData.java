package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.quest.requirement.QuestRequirement;
import dev.matswuuu.simulator.quest.reward.QuestReward;
import lombok.Data;

import java.util.List;

@Data
public class QuestData {

    private String id;
    private List<QuestRequirement> requirements;
    private List<QuestReward> rewards;

    public boolean isCompleted() {
        return getRequirements().stream().allMatch(QuestRequirement::isCompleted);
    }

}
