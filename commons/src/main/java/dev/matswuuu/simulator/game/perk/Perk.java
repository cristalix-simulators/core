package dev.matswuuu.simulator.game.perk;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import lombok.Data;

@Data
public class Perk implements GameObject {

    public static final String TYPE = "perk";

    private String name;
    private String displayName;
    private String description;
    private TextureDisplay textureDisplay;

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String getDescription() {
        return description;
    }

    @Override
    public Display getDisplay() {
        return textureDisplay;
    }

}
