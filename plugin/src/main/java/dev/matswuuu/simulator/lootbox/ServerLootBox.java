package dev.matswuuu.simulator.lootbox;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.bukkit.entity.Entity;

@EqualsAndHashCode(callSuper = true)
@Data
public class ServerLootBox extends LootBox {

    @JsonIgnore
    private Entity entity;

}
