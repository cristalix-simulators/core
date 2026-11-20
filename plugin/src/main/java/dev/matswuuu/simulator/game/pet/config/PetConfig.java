package dev.matswuuu.simulator.game.pet.config;

import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.pet.PetDefinition;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Collection;
import java.util.Collections;
import java.util.Set;

@Data
public class PetConfig implements GameObjectConfig {

    private Set<@Valid PetDefinition> pets = Collections.emptySet();
    @Min(1)
    private int maxActivePets;

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        return pets;
    }

}
