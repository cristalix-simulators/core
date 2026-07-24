package dev.matswuuu.simulator.lootbox.config;

import lombok.Data;

import java.util.Optional;
import java.util.Set;

@Data
public class LootBoxConfig {

    private Set<LootBoxDefinition> lootBoxes;

}
