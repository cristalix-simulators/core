package dev.matswuuu.simulator.world;

import dev.matswuuu.simulator.requirement.HasRequirements;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.util.List;
import java.util.Set;

@SuperBuilder
@Getter
public class SimulatorWorld extends GameWorld implements HasRequirements {

    private final String id;
    private final String displayName;
    private final String description;
    private final TextureDisplay previewTexture;
    private final int index;
    private final int teleportY;
    private final Set<Requirement> requirements;
    @Setter
    private List<? extends WorldEntity> entityMetadata;

}
