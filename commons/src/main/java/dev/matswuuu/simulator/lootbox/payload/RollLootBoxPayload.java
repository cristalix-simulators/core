package dev.matswuuu.simulator.lootbox.payload;

import dev.matswuuu.simulator.lootbox.LootBoxReward;
import dev.matswuuu.simulator.lootbox.option.SpeedRollOption;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class RollLootBoxPayload {

    private int count;
    private SpeedRollOption.RollSpeed speed;

    private List<LootBoxReward> result;

    public RollLootBoxPayload(int count, SpeedRollOption.RollSpeed speed) {
        this.count = count;
        this.speed = speed;
    }

}
