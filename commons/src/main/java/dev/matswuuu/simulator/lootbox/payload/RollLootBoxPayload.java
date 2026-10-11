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
public class RollLootBoxPayload {

    private String lootBoxId;
    private int count;
    private SpeedRollOption.RollSpeed speed;

    private List<? extends LootBoxReward> result;
    private PlayerLootBoxData updatedData;

    public RollLootBoxPayload(String lootBoxId, int count, SpeedRollOption.RollSpeed speed) {
        this.lootBoxId = lootBoxId;
        this.count = count;
        this.speed = speed;
    }

}
