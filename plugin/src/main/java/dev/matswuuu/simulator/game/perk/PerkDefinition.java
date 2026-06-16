package dev.matswuuu.simulator.game.perk;

import dev.matswuuu.simulator.game.GameObjectDefinition;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public abstract class PerkDefinition implements GameObjectDefinition<Perk> {

    @NotBlank
    private String name;
    @NotBlank
    private String displayName;
    @NotBlank
    private String description;

}
