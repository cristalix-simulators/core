package dev.matswuuu.simulator.visual;

import lombok.Data;

@Data
public class TextureDisplay {

    private String path;
    private String hash;

    public boolean isValid() {
        return path != null && !path.isEmpty();
    }

}
