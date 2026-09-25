package dev.matswuuu.simulator.player.inventory;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class InventorySortSettings {

    public enum RarityMode {
        ASC,
        DESC
    }

    public enum StatDirection {
        DESC,
        ASC
    }

    private RarityMode rarityMode;
    private StatDirection statDirection;
    private List<String> orderedStatNames;

    public List<String> getOrderedStatNames() {
        return orderedStatNames == null ? new ArrayList<String>() : new ArrayList<String>(orderedStatNames);
    }

    public void setOrderedStatNames(List<String> orderedStatNames) {
        this.orderedStatNames = orderedStatNames == null
                ? new ArrayList<String>()
                : new ArrayList<String>(orderedStatNames);
    }
}
