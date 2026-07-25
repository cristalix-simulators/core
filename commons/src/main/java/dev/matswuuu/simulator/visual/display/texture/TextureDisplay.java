package dev.matswuuu.simulator.visual.display.texture;

import dev.matswuuu.simulator.visual.display.Display;
import lombok.Data;

@Data
public class TextureDisplay implements Display {

    public static final String TYPE = "texture";

    private String path;
    private String hash;

    public boolean isValid() {
        String path = getPath();
        return path != null && !path.isEmpty();
    }

}
