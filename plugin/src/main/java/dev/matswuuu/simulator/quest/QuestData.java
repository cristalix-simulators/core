package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.requriement.HasRequirements;
import dev.matswuuu.simulator.requriement.config.Requirement;
import dev.matswuuu.simulator.reward.HasRewards;
import dev.matswuuu.simulator.reward.config.Reward;
import lombok.Data;

import java.util.List;
import java.util.Set;

@Data
public class QuestData implements HasRequirements, HasRewards {

    private String id;
    private Set<Requirement> requirements;
    private List<Reward> rewards;

    @Override
    public Set<Requirement> getRequirements() {
        return requirements;
    }

    @Override
    public List<Reward> getRewards() {
        return rewards;
    }

}
