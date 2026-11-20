package dev.matswuuu.simulator.player.inventory;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * Describes which inventory items should be loaded. The client only describes the
 * strategy, the server resolves it into item checks and stays authoritative.
 *
 * <p>Every configured check must pass for an item to be loaded; an unset check accepts
 * every item.
 */
@NoArgsConstructor
@AllArgsConstructor
@Data
public class InventoryLoadStrategy {

    /**
     * {@code GameObject.REGISTRY} subtypes allowed to load. Empty means every type.
     */
    @SerializedName("types")
    private Set<String> types;

    public static InventoryLoadStrategy all() {
        return new InventoryLoadStrategy(new HashSet<>());
    }

    public static InventoryLoadStrategy ofTypes(String... types) {
        return ofTypes(Arrays.asList(types));
    }

    public static InventoryLoadStrategy ofTypes(Collection<String> types) {
        return new InventoryLoadStrategy(new HashSet<>(types));
    }

    public Set<String> getTypes() {
        return types == null ? new HashSet<>() : new HashSet<>(types);
    }

    public void setTypes(Set<String> types) {
        this.types = types == null ? new HashSet<>() : new HashSet<>(types);
    }

}
