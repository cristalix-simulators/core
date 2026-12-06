package dev.matswuuu.simulator.lootbox;

import com.fasterxml.jackson.annotation.JsonIgnore;
import dev.matswuuu.simulator.visual.worlddisplay.WorldDisplay;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
public class ServerLootBox extends LootBox {

    @JsonIgnore
    private Location location;
    @JsonIgnore
    private List<String> headerResources;
    /**
     * Armor stand wearing the item, present only when the loot box display is an item.
     */
    @JsonIgnore
    @Nullable
    private Entity entity;
    /**
     * World display visual object, present only when the loot box display is not an item.
     */
    @JsonIgnore
    @Nullable
    private WorldDisplay worldDisplay;

}
