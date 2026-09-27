package dev.matswuuu.simulator.quest.payload;

import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class NodeSettings {

    private double[] pos;
    private double[] rotation;
    private TextureDisplay texture;
    private TextureDisplay locked;
    private TextureDisplay excluded;
    private TextureDisplay available;
    private TextureDisplay affordable;
    private TextureDisplay unlocked;
    private Integer defaultColor;
    private Integer hoverColor;
    private Integer activeColor;
    private Integer nonActiveColor;

}
