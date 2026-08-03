package dev.matswuuu.simulator.visual.display.item;

import com.fasterxml.jackson.annotation.JsonProperty;
import dev.matswuuu.config.bukkit.itemstack.ItemStackProperties;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class BukkitItemDisplay implements ItemDisplay {

    public static final String TYPE = "bukkit-item";
    @NotNull
    private ItemStackProperties itemStack;

    @JsonProperty("item")
    @SuppressWarnings("unchecked")
    @Override
    public <T> T getItem() {
        return (T) itemStack.getItemStack();
    }

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    public ItemStackProperties getItemStack() {
        return itemStack;
    }

    @Override
    public BukkitItemDisplay copy() {
        BukkitItemDisplay display = new BukkitItemDisplay();
        display.setItemStack(itemStack);
        return display;
    }

}
