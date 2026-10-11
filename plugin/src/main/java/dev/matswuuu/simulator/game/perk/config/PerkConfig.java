package dev.matswuuu.simulator.game.perk.config;

import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Collection;
import java.util.Set;

@Data
public class PerkConfig implements GameObjectConfig {

    @NotEmpty
    private Set<@Valid PerkDefinition> perks;

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        return perks;
    }

}
