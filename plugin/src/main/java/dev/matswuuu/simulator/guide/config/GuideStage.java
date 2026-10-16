package dev.matswuuu.simulator.guide.config;

import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.reward.HasRewards;
import dev.matswuuu.simulator.reward.config.Reward;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.*;

@Data
public class GuideStage implements HasRewards {

    @NotBlank
    private String id;
    @NotBlank
    private String displayName;
    private Set<@NotBlank String> relativeTutorials = Collections.emptySet();
    @NotEmpty
    private List<@Valid GuideRequirement> requirements;
    private List<@Valid Reward> rewards = Collections.emptyList();

    @Override
    public List<Reward> getRewards() {
        return rewards;
    }

}
