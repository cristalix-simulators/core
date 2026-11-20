package dev.matswuuu.simulator.player;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class ItemPickupPayload {

    public static final String CHANNEL = "sim:item-pickup";

    /**
     * Pickups with the same key that have not started flying yet are merged into one stack.
     */
    @SerializedName("key")
    private String key;
    @SerializedName("item")
    private GameObject item;
    @SerializedName("amount")
    private BigNumber amount;

}
