package dev.matswuuu.simulator.stat.config;

import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public abstract class StatDefinition {

    @NotBlank
    private String name;
    @NotBlank
    private String displayName;
    @NotBlank
    private String description;
    private TextureDisplay textureDisplay;

    public abstract Stat createStat();

}
