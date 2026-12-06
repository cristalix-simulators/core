package dev.matswuuu.simulator.lootbox;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.lootbox.option.SpeedRollOption;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

import java.util.List;
import java.util.Set;

@Data
public class PlayerLootBoxData {

    @SerializedName("availableSpeeds")
    private Set<SpeedRollOption.RollSpeed> availableSpeeds;
    @SerializedName("availableCounts")
    private Set<Integer> availableCounts;
    @SerializedName("droppedRewards")
    private Set<String> droppedRewards;
    @SerializedName("bannedRewards")
    private Set<String> bannedRewards;
    @SerializedName("balance")
    private BigNumber balance;
    @SerializedName("discount")
    private double discount;
    @SerializedName("keys")
    private BigNumber keys;
    @SerializedName("keyEmoji")
    private String keyEmoji;
    @SerializedName("headerBalances")
    private List<LootBoxHeaderBalance> headerBalances;

}
