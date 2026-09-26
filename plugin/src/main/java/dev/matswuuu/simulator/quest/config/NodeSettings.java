package dev.matswuuu.simulator.quest.config;

import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class NodeSettings {

    @NotEmpty
    @NotNull
    private double[] pos;
    @NotNull
    private double[] rotation = {};
    @Valid
    private TextureDisplay texture;
    @Valid
    private TextureDisplay locked;
    @Valid
    private TextureDisplay excluded;
    @Valid
    private TextureDisplay available;
    @Valid
    private TextureDisplay affordable;
    @Valid
    private TextureDisplay unlocked;

}
