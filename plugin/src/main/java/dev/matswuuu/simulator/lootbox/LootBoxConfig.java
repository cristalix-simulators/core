package dev.matswuuu.simulator.lootbox;

import lombok.Data;

import java.util.Set;

@Data
public class LootBoxConfig {

    private Set<LootBoxDefinition> lootBoxes;

}
