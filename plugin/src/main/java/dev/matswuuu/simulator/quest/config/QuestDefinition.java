package dev.matswuuu.simulator.quest.config;

import dev.matswuuu.simulator.quest.config.reward.QuestRewardDefinition;
import dev.matswuuu.simulator.requriement.config.Requirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class QuestDefinition {

    @NotBlank
    private String id;
    @NotEmpty
    private List<@Valid Requirement> requirements;
    @NotEmpty
    private List<@Valid QuestRewardDefinition> rewards;

}
