package dev.matswuuu.simulator.battlepass.config;

import gg.cristalix.wada.component.menu.battlepass.data.reward.RewardType;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class BattlePassLevel {

    @Positive
    private int requiredXp;
    @NotNull
    private RewardType rewardType;
    @NotEmpty
    private List<>

}
