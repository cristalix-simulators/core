package dev.matswuuu.simulator.game.booster.config;

import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Collection;
import java.util.Set;

@Data
public class BoosterItemConfig implements GameObjectConfig {

    @NotEmpty
    private Set<@Valid BoosterItemDefinition> boosters;

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        return boosters;
    }

}
