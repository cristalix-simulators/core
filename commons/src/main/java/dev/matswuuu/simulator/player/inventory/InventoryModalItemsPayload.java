package dev.matswuuu.simulator.player.inventory;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.game.GameObject;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class InventoryModalItemsPayload {

    public static final String REQUEST_CHANNEL = "sim:inv-modal-req";
    public static final String RESPONSE_CHANNEL = "sim:inv-modal-res";

    // Request
    @SerializedName("offset")
    private int offset;
    @SerializedName("loadStrategy")
    private InventoryLoadStrategy loadStrategy;

    // Response
    @SerializedName("totalCount")
    private int totalCount;
    @SerializedName("items")
    private List<? extends GameObject> items;

    public InventoryModalItemsPayload(int offset, InventoryLoadStrategy loadStrategy) {
        this.offset = offset;
        this.loadStrategy = loadStrategy;
    }

}
