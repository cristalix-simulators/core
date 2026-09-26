package dev.matswuuu.simulator.player.inventory;

import dev.matswuuu.simulator.game.GameObject;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class RequestLoadItemsPayload {

    private UUID playerId;
    private String pageId;
    private int offset;

    private int maxSelected;
    private int limit;
    private int count;
    private List<? extends GameObject> items;

    private InventorySortSettings sortSettings;

    public RequestLoadItemsPayload(UUID playerId, String pageId, int offset) {
        this.playerId = playerId;
        this.pageId = pageId;
        this.offset = offset;
    }

    public RequestLoadItemsPayload(UUID playerId, String pageId, int offset, InventorySortSettings sortSettings) {
        this.playerId = playerId;
        this.pageId = pageId;
        this.offset = offset;
        this.sortSettings = sortSettings;
    }

}
