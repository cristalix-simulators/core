package dev.matswuuu.simulator.achievement.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import ru.cristalix.core.achivements.AchievementEnvironment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Data
public class AchievementConfig {

    /**
     * Read once on startup. {@code null} falls back to the {@code ACHIEVEMENTS_ENV} environment variable,
     * which itself defaults to production.
     */
    @NotNull
    private AchievementEnvironment environment = AchievementEnvironment.STAGING;

    @Positive
    private int syncIntervalSeconds = 5;

    @NotNull
    private List<@NotNull @Valid AchievementDefinition> achievements = Collections.emptyList();

    public boolean isEnabled() {
        return !achievements.isEmpty();
    }

}
