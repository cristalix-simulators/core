package dev.matswuuu.simulator.world;

import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import lombok.Data;

@Data
public class WorldData {

    private String id;
    private String displayName;
    private String description;
    private TextureDisplay previewTexture;

}
