package dev.matswuuu.simulator.quest.config;

import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import gg.cristalix.wada.color.Color;
import gg.cristalix.wada.color.palette.Palette;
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
    private Color defaultColor = Palette.BLUE;
    private Color hoverColor = Palette.BLUE_LIGHT;
    private Color activeColor = Palette.BLUE_MIDDLE;
    private Color nonActiveColor = Palette.BLUE_DARK;

}
