package dev.matswuuu.simulator.world;

import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import dev.matswuuu.world.BaseWorld;
import lombok.Builder;
import lombok.Data;

@Builder
@Data
public class SimulatorWorld {

    public static final long NO_CONSTANT_TIME = -1;

    private final String id;
    private final String displayName;
    private final String description;
    private final TextureDisplay previewTexture;
    private final BaseWorld map;
    @Builder.Default
    private final long constantTime = NO_CONSTANT_TIME;
    private final int index;

}
