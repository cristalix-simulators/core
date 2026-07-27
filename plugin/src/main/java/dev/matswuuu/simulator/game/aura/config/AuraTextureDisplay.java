package dev.matswuuu.simulator.game.aura.config;

import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class AuraTextureDisplay extends TextureDisplay {

    private String name;

}
