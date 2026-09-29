package dev.matswuuu.simulator.quest.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class QuestBranchDefinition {

    @NotBlank
    private String id;
    @NotBlank
    private String displayName;
    @NotEmpty
    private List<@Valid @NotNull QuestDefinition> quests;

}
