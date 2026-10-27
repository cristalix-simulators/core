package dev.matswuuu.simulator.guide.config;

import dev.matswuuu.simulator.reward.HasRewards;
import dev.matswuuu.simulator.reward.config.Reward;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.*;

@Data
public class GuideStage implements HasRewards {

    @NotBlank
    private String id;
    @NotBlank
    private String displayName;
    private boolean hidden;
    private Set<@NotBlank String> relativeTutorials = Collections.emptySet();

    /**
     * Completed one by one in list order: a requirement begins only after the previous one is completed, and the
     * stage is completed after the last one.
     */
    @NotEmpty
    private List<@Valid GuideRequirement> requirements;
    private List<@Valid Reward> rewards = Collections.emptyList();

    /**
     * Outgoing edges of the stage graph, see {@link GuideTransition}. An empty list makes this stage terminal.
     */
    private List<@Valid GuideTransition> next = Collections.emptyList();

    @Override
    public List<Reward> getRewards() {
        return rewards;
    }

}
