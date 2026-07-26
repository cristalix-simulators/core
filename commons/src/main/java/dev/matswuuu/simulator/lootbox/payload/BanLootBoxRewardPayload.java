package dev.matswuuu.simulator.lootbox.payload;

import dev.matswuuu.simulator.lootbox.LootBoxReward;
import dev.matswuuu.simulator.lootbox.PlayerLootBoxData;
import dev.matswuuu.simulator.lootbox.option.SpeedRollOption;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class BanLootBoxRewardPayload {

    private String lootBoxId;
    private String rewardId;
    private boolean banned;

}
