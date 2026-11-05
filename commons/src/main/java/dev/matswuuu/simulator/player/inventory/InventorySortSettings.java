package dev.matswuuu.simulator.player.inventory;

import com.google.gson.annotations.SerializedName;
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
        @SerializedName("ASC")
        ASC,
        @SerializedName("DESC")
        DESC
    }

    public enum StatDirection {
        @SerializedName("DESC")
        DESC,
        @SerializedName("ASC")
        ASC
    }

    @SerializedName("rarityMode")
    private RarityMode rarityMode;
    @SerializedName("statDirection")
    private StatDirection statDirection;
    @SerializedName("orderedStatNames")
    private List<String> orderedStatNames;

    public List<String> getOrderedStatNames() {
        return orderedStatNames == null ? new ArrayList<>() : new ArrayList<>(orderedStatNames);
    }

    public void setOrderedStatNames(List<String> orderedStatNames) {
        this.orderedStatNames = orderedStatNames == null
                ? new ArrayList<>()
                : new ArrayList<>(orderedStatNames);
    }
}
