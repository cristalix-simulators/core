package dev.matswuuu.simulator.game.pet.config;

import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Collection;
import java.util.Set;

@Data
public class PetConfig implements GameObjectConfig {

    @NotEmpty
    private Set<PetDefinition> pets;
    private int maxActivePets = 3;

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        return pets;
    }

}
