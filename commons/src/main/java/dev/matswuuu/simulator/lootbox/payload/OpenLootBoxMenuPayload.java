package dev.matswuuu.simulator.lootbox.payload;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.lootbox.LootBox;
import dev.matswuuu.simulator.lootbox.PlayerLootBoxData;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class OpenLootBoxMenuPayload {

    @SerializedName("lootBox")
    private LootBox lootBox;
    @SerializedName("playerData")
    private PlayerLootBoxData playerData;

}
