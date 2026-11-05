package dev.matswuuu.simulator.player.inventory;

import com.google.gson.annotations.SerializedName;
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

    @SerializedName("playerId")
    private UUID playerId;
    @SerializedName("pageId")
    private String pageId;
    @SerializedName("offset")
    private int offset;

    @SerializedName("maxSelected")
    private int maxSelected;
    @SerializedName("limit")
    private int limit;
    @SerializedName("count")
    private int count;
    @SerializedName("items")
    private List<? extends GameObject> items;

    @SerializedName("sortSettings")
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
