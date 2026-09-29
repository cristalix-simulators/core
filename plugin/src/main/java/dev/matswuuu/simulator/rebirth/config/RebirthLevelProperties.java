package dev.matswuuu.simulator.rebirth.config;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.requirement.HasRequirements;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.stat.EnrichingStatsProvider;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.reward.HasRewards;
import dev.matswuuu.simulator.reward.config.Reward;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Data
public class RebirthLevelProperties implements HasRequirements, HasRewards {

    @Min(1)
    private int rebirth;
    @Valid
    @NotNull
    private Requirement mainRequirement;
    private Set<@Valid Requirement> requirements = Collections.emptySet();
    @NotEmpty
    private List<@Valid Reward> rewards;

    @Override
    public Set<Requirement> getRequirements() {
        return Stream.concat(Stream.of(mainRequirement), requirements.stream())
                .collect(Collectors.toUnmodifiableSet());
    }

    public Set<Requirement> getSubrequirements() {
        return requirements;
    }

    @Override
    public List<Reward> getRewards() {
        return rewards;
    }

}
