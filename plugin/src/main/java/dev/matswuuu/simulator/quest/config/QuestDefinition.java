package dev.matswuuu.simulator.quest.config;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.matswuuu.simulator.quest.config.requirement.BooleanRequirementDefinition;
import dev.matswuuu.simulator.quest.config.requirement.NumberRequirementDefinition;
import dev.matswuuu.simulator.quest.config.requirement.QuestRequirementDefinition;
import dev.matswuuu.simulator.quest.config.reward.QuestRewardDefinition;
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
    private List<@Valid QuestRequirementDefinition> requirements;
    @NotEmpty
    private List<@Valid QuestRewardDefinition> rewards;

}
