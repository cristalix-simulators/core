package dev.matswuuu.simulator.player.inventory;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class SelectableItemUpdatePayload {

    @SerializedName("pageId")
    private String pageId;
    @SerializedName("itemId")
    private UUID itemId;
    @SerializedName("itemName")
    private String itemName;
    @SerializedName("selected")
    private boolean selected;
    @SerializedName("locked")
    private boolean locked;

    public SelectableItemUpdatePayload(String pageId,
                                       String itemName,
                                       boolean selected,
                                       boolean locked) {
        this.pageId = pageId;
        this.itemName = itemName;
        this.selected = selected;
        this.locked = locked;
    }

}
