package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.simulator.lootbox.config.LootBoxDefinition;
import lombok.Data;
import org.bukkit.entity.Entity;

@Data
public class LootBox {

    private final LootBoxDefinition definition;
    private Entity entity;

}
