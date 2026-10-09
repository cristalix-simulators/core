package dev.matswuuu.simulator.guide.config;

import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.reward.HasRewards;
import dev.matswuuu.simulator.reward.config.Reward;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Data
public class GuideStage implements HasRewards {

    @NotBlank
    private String id;
    @NotBlank
    private String displayName;
    @NotEmpty
    private List<@Valid Requirement> requirements;
    private List<@Valid Reward> rewards = Collections.emptyList();

    @Override
    public List<Reward> getRewards() {
        return rewards;
    }

}
