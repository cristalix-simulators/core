package dev.matswuuu.simulator.game.aura.config;

import dev.matswuuu.simulator.aura.AuraDefinition;
import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Collection;
import java.util.Collections;
import java.util.Set;

@Data
public class AuraConfig implements GameObjectConfig {

    private Set<@Valid AuraDefinition> auras = Collections.emptySet();

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        return auras;
    }

}
