package dev.matswuuu.simulator.visual;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import dev.matswuuu.config.bukkit.itemstack.ItemStackProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.bukkit.inventory.ItemStack;

@Data
public class BukkitItemDisplay implements ItemDisplay {

    public static final String TYPE = "bukkit";
    @NotNull
    private ItemStackProperties itemStack;

    @SuppressWarnings("unchecked")
    @Override
    public <T> T getItem() {
        return (T) itemStack.getItemStack();
    }

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    public ItemStackProperties getItemStack() {
        return itemStack;
    }

}
