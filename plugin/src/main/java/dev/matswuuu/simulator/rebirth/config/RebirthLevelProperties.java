package dev.matswuuu.simulator.rebirth.config;

import dev.matswuuu.simulator.rebirth.config.requirement.RebirthRequirement;
import dev.matswuuu.simulator.rebirth.config.upgrade.RebirthUpgrade;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.Collections;
import java.util.Set;

@Data
public class RebirthLevelProperties {

    @Min(1)
    private int rebirth;
    @Positive
    private int rebirthPoints;
    @NotNull
    private RebirthRequirement mainRequirement;
    private Set<RebirthRequirement> requirements = Collections.emptySet();
    @NotEmpty
    private Set<RebirthUpgrade> upgrades;

}
