package dev.matswuuu.simulator.battlepass.config;

import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class BattlePassLevel {

    @Positive
    private int requiredXp;

}
