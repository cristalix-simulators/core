package dev.matswuuu.simulator.visual;

import lombok.Data;

@Data
public class TextureDisplay {

    private String path;
    private String hash;

    public boolean isValid() {
        String path = getPath();
        return path != null && !path.isEmpty();
    }

}
