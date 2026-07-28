package dev.matswuuu.simulator.lootbox.payload;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class BanLootBoxRewardPayload {

    private String lootBoxId;
    private String rewardId;
    private boolean banned;

}
