package dev.matswuuu.simulator.player.inventory;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class SelectableItemUpdatePayload {

    private String pageId;
    private UUID itemId;
    private String itemName;
    private boolean selected;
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
