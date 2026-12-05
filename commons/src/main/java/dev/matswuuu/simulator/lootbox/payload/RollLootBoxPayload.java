package dev.matswuuu.simulator.lootbox.payload;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.lootbox.LootBoxReward;
import dev.matswuuu.simulator.lootbox.PlayerLootBoxData;
import dev.matswuuu.simulator.lootbox.option.SpeedRollOption;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor
@Data
public class RollLootBoxPayload {

    @SerializedName("lootBoxId")
    private String lootBoxId;
    @SerializedName("count")
    private int count;
    @SerializedName("speed")
    private SpeedRollOption.RollSpeed speed;
    @SerializedName("withKey")
    private boolean withKey;

    @SerializedName("result")
    private List<? extends LootBoxReward> result;
    @SerializedName("updatedData")
    private PlayerLootBoxData updatedData;

    public RollLootBoxPayload(String lootBoxId, int count, SpeedRollOption.RollSpeed speed, boolean withKey) {
        this.lootBoxId = lootBoxId;
        this.count = count;
        this.speed = speed;
        this.withKey = withKey;
    }

}
