package dev.matswuuu.simulator.quest.config;

import dev.matswuuu.simulator.requirement.HasRequirements;
import dev.matswuuu.simulator.requirement.config.Requirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Collections;
import java.util.List;
import java.util.Set;

@Data
public class QuestBranchDefinition implements HasRequirements {

    @NotBlank
    private String id;
    @NotBlank
    private String displayName;
    @NotEmpty
    private List<@Valid @NotNull QuestDefinition> quests;
    /**
     * The gate on the branch as a whole, resolved against the player when the menu is built.
     * Empty, which is what a config that does not set it gets, leaves the branch open to everyone.
     *
     * <p>Only the requirement types that read their progress from player state resolve here:
     * a branch has no progress of its own to record a one-time requirement against.
     */
    private Set<@Valid @NotNull Requirement> requirements = Collections.emptySet();

    @Override
    public Set<Requirement> getRequirements() {
        return requirements;
    }

}
