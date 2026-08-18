package dev.matswuuu.simulator.world;

import java.util.Optional;
import java.util.UUID;

public interface CustomWorldHolder {

    Optional<CustomWorldData> getWorldData(UUID worldId);

}
