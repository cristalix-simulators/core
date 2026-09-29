package dev.matswuuu.simulator.quest.config;

import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.reward.HasRewards;
import dev.matswuuu.simulator.reward.config.Reward;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Collections;
import java.util.List;
import java.util.Set;

@Data
public class QuestDefinition implements HasRewards {

    @NotBlank
    private String id;
    @NotBlank
    private String displayName;
    @NotEmpty
    private Set<@Valid Requirement> requirements;
    @NotEmpty
    private List<@Valid Reward> rewards;
    private List<@NotBlank String> parents = Collections.emptyList();
    @Valid
    @NotNull
    private NodeSettings nodeSettings = new NodeSettings();

    @Override
    public List<Reward> getRewards() {
        return rewards;
    }

}
