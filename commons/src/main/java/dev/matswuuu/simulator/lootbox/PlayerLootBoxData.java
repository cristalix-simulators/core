package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.simulator.lootbox.option.SpeedRollOption;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Set;

@Accessors(chain = true)
@Data
public class PlayerLootBoxData {

    private Set<SpeedRollOption.RollSpeed> availableSpeeds;
    private Set<Integer> availableCounts;
    private Set<String> droppedRewards;
    private Set<String> bannedRewards;
    private BigNumber balance;
    private double discount;

}
