package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.HasRequirements;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.reward.HasRewards;
import dev.matswuuu.simulator.reward.config.Reward;
import lombok.Data;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Data
public class QuestData implements HasRequirements, HasRewards {

    private String id;
    private Map<String, BigNumber> requirementsProgress = new HashMap<>();
    private Map<String, Requirement> requirements = new HashMap<>();
    private List<Reward> rewards;

    @Override
    public Set<Requirement> getRequirements() {
        return Set.copyOf(requirements.values());
    }

    @Override
    public List<Reward> getRewards() {
        return rewards;
    }

    public void addProgress(String id, BigNumber progress) {
        requirementsProgress.merge(id, progress, (a, b) -> a.copy().add(b));
    }

}
