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
    @DurationMin(minutes = 1)
    @NotNull
    private Duration updateInterval;
    @NotEmpty
    private List<@Valid BattlePassQuest> quests;

}
