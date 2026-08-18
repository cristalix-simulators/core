package dev.matswuuu.simulator.world;

import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import dev.matswuuu.world.BaseWorld;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

@SuperBuilder
@Getter
public class SimulatorWorld extends GameWorld {

    private final String id;
    private final String displayName;
    private final String description;
    private final TextureDisplay previewTexture;
    private final int index;

}
