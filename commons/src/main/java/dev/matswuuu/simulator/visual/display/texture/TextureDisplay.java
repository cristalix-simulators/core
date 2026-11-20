package dev.matswuuu.simulator.visual.display.texture;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.Data;

@Data
public class TextureDisplay implements Display {

    public static final String TYPE = "texture";

    @SerializedName("path")
    private String path;
    @SerializedName("hash")
    private String hash;
    @SerializedName("frames")
    private int frames;
    @SerializedName("fps")
    private int fps;

    public boolean isValid() {
        String path = getPath();
        return path != null && !path.isEmpty();
    }

    @Override
    public TextureDisplay copy() {
        TextureDisplay display = new TextureDisplay();
        copyTo(display);
        return display;
    }

    protected void copyTo(TextureDisplay target) {
        target.setPath(getPath());
        target.setHash(getHash());
        target.setFrames(getFrames());
        target.setFps(getFps());
    }

}
