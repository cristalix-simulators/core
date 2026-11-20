package dev.matswuuu.simulator.achievement.config;

import dev.matswuuu.simulator.requirement.config.Requirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AchievementDefinition {

    /**
     * Metric key for {@link AchievementType#METRIC} and {@link AchievementType#BOOLEAN}, achievement
     * key for {@link AchievementType#ACHIEVEMENT}. Must match the global-achievement catalog.
     */
    @NotBlank
    private String key;

    @NotNull
    private AchievementType type;

    /**
     * Drives the progress. For {@link AchievementType#METRIC} the accumulated progress is the metric
     * value; the requirement target only matters to the requirement system and should be set to the
     * metric's {@code maxValue}.
     */
    @NotNull
    @Valid
    private Requirement requirement;

}
