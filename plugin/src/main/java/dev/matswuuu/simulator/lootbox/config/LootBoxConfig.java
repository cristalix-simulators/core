package dev.matswuuu.simulator.lootbox.config;

import lombok.Data;

import java.util.Optional;
import java.util.Set;

@Data
public class LootBoxConfig {

    private Set<LootBoxDefinition> lootBoxes;

    public Optional<LootBoxDefinition> getDefinition(String id) {
        return lootBoxes.stream()
                .filter(lootBoxDefinition -> lootBoxDefinition.getId().equals(id))
                .findFirst();
    }

}
