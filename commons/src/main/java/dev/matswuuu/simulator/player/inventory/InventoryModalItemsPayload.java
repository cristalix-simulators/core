package dev.matswuuu.simulator.player.inventory;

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
    private int offset;
    private InventoryLoadStrategy loadStrategy;

    // Response
    private int totalCount;
    private List<? extends GameObject> items;

    public InventoryModalItemsPayload(int offset, InventoryLoadStrategy loadStrategy) {
        this.offset = offset;
        this.loadStrategy = loadStrategy;
    }

}
