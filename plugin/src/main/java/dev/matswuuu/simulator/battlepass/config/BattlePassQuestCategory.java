package dev.matswuuu.simulator.battlepass.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;
import java.util.List;

@Data
public class BattlePassQuestCategory {

    @NotBlank
    private String id;
    @NotBlank
    private String displayName;
    private Duration updateInterval = Duration.ofSeconds(-1);
    @NotEmpty
    private List<@Valid BattlePassQuest> quests;

}
