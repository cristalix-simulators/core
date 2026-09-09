package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.guide.payload.OpenGuideMenuPayload;
import dev.matswuuu.simulator.quest.reward.QuestReward;
import dev.matswuuu.simulator.requriement.HasRequirements;
import dev.matswuuu.simulator.requriement.config.Requirement;
import lombok.Data;

import java.util.List;
import java.util.Set;

@Data
public class QuestData implements HasRequirements {

    private String id;
    private Set<Requirement> requirements;
    private List<QuestReward> rewards;

    @Override
    public Set<Requirement> getRequirements() {
        return requirements;
    }

}
