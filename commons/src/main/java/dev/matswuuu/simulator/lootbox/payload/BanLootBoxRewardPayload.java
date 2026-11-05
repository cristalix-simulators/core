package dev.matswuuu.simulator.lootbox.payload;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class BanLootBoxRewardPayload {

    @SerializedName("lootBoxId")
    private String lootBoxId;
    @SerializedName("rewardId")
    private String rewardId;
    @SerializedName("banned")
    private boolean banned;

}
