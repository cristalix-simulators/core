package dev.matswuuu.simulator.battlepass.config;

import dev.matswuuu.simulator.requriement.config.Requirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;

@Data
public class BattlePassQuest {

    @Positive
    private int xpReward;
    @Valid
    @NotNull
    private Requirement requirement;

}
