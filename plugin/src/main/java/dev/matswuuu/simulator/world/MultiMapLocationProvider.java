package dev.matswuuu.simulator.world;

import dev.matswuuu.config.wada.world.LocationProvider;
import dev.matswuuu.config.wada.world.WorldObjectProperties;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.WorldPoint;
import org.bukkit.Location;

import java.util.Optional;

public class MultiMapLocationProvider implements LocationProvider {

    private final SimulatorWorldService worldService;

    public MultiMapLocationProvider(SimulatorWorldService worldService) {
        this.worldService = worldService;
    }

    @Override
    public Location getLocation(WorldObjectProperties properties) {
        for (SimulatorWorld world : worldService.getWorlds()) {
            BaseWorld map = world.getMap();
            Optional<WorldPoint> worldPoint = map.getPoint(properties.getLocation());
            if (worldPoint.isPresent()) {
                return worldPoint.get().getAdjustedLocation();
            }
        }

        throw new IllegalStateException("Location not found: %s".formatted(properties.getLocation()));
    }

}
