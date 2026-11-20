package dev.matswuuu.simulator.player;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Shows a picked up item with its amount at a world position for a moment.
 */
@AllArgsConstructor
@NoArgsConstructor
@Data
public class WorldItemPickupPayload {

    public static final String CHANNEL = "sim:world-item-pickup";

    /**
     * World position {@code [x, y, z]} the item is shown at.
     */
    @SerializedName("pos")
    private double[] pos;
    @SerializedName("item")
    private GameObject item;
    @SerializedName("amount")
    private BigNumber amount;

}
