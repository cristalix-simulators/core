package dev.matswuuu.simulator.game.perk.config;

import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.game.perk.Perk;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PerkDefinition implements GameObjectDefinition<Perk> {

    @NotBlank
    private String name;
    @NotBlank
    private String displayName;
    @NotBlank
    private String description;
    @NotNull
    private TextureDisplay textureDisplay;

}
