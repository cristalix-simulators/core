package dev.matswuuu.simulator.world;

import com.google.gson.annotations.SerializedName;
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

    @SerializedName("location")
    private double[] location;
    @SerializedName("price")
    private NavigableMap<Integer, BigNumber> price;
    @SerializedName("rewards")
    private Set<LootBoxReward> rewards;

}