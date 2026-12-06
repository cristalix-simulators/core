package dev.matswuuu.simulator.lootbox;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * A balance of the player shown in the header of a loot box next to the one of its currency.
 */
@NoArgsConstructor
@AllArgsConstructor
@Data
public class LootBoxHeaderBalance {

    @SerializedName("emoji")
    private String emoji;
    @SerializedName("value")
    private BigNumber value;

}
