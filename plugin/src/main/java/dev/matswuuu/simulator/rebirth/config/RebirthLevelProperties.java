package dev.matswuuu.simulator.rebirth.config;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.requriement.HasRequirements;
import dev.matswuuu.simulator.requriement.config.Requirement;
import dev.matswuuu.simulator.stat.EnrichingStatsProvider;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.upgrade.HasUpgrades;
import dev.matswuuu.simulator.upgrade.config.StatUpgrade;
import dev.matswuuu.simulator.upgrade.config.Upgrade;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.Collection;
import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Data
public class RebirthLevelProperties implements HasRequirements, HasUpgrades {

    @Min(1)
    private int rebirth;
    @Valid
    @NotNull
    private Requirement mainRequirement;
    private Set<@Valid Requirement> requirements = Collections.emptySet();
    @NotEmpty
    private Set<@Valid Upgrade> upgrades;

    @Override
    public Set<Requirement> getRequirements() {
        return Stream.concat(Stream.of(mainRequirement), requirements.stream())
                .collect(Collectors.toUnmodifiableSet());
    }

    public Set<Requirement> getSubrequirements() {
        return requirements;
    }

    @Override
    public Set<Upgrade> getUpgrades() {
        return upgrades;
    }

}
