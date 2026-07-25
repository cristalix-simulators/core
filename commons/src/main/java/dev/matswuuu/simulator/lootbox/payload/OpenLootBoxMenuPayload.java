package dev.matswuuu.simulator.lootbox.payload;

import dev.matswuuu.simulator.lootbox.LootBox;
import dev.matswuuu.simulator.lootbox.PlayerLootBoxData;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class OpenLootBoxMenuPayload {

    private LootBox lootBox;
    private PlayerLootBoxData playerData;

}
