package dev.matswuuu.simulator.game.resource.config;

import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class GameResourceDefinition implements GameObjectDefinition<GameResource> {

    @NotBlank
    private String name;
    @NotBlank
    private String displayName;
    @NotBlank
    private String description;
    @NotNull
    private TextureDisplay textureDisplay;
    private String emoji;
    private BigNumber value;

}
