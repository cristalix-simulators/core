package dev.matswuuu.simulator.quest.config;

import dev.matswuuu.simulator.quest.QuestBranch;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class QuestConfig {

    @NotEmpty
    private List<@Valid QuestBranchDefinition> branches;

}
