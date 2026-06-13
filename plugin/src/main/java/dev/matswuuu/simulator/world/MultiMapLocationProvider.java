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
        return worldService.requireLocation(properties.getLocation());
    }

}
