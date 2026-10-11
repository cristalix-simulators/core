package dev.matswuuu.simulator.world;

import dev.matswuuu.simulator.lootbox.LootBoxReward;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.*;

import java.util.NavigableMap;
import java.util.Set;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class LootBoxWorldEntity extends WorldEntity {

    public static final String TYPE = "lootbox";

    private double[] location;
    private NavigableMap<Integer, BigNumber> price;
    private Set<LootBoxReward> rewards;

}