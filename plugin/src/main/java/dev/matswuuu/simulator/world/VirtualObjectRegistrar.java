package dev.matswuuu.simulator.world;

import dev.matswuuu.simulator.world.config.CubeDefinition;
import dev.matswuuu.simulator.world.config.CylinderDefinition;
import dev.matswuuu.simulator.world.config.PointDefinition;
import dev.matswuuu.simulator.world.config.PolygonDefinition;
import dev.matswuuu.simulator.world.config.SphereDefinition;
import dev.matswuuu.simulator.world.config.WorldObjectDefinition;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.WorldObject;
import dev.matswuuu.world.WorldVectors;
import dev.matswuuu.world.zone.Cube;
import dev.matswuuu.world.zone.Cylinder;
import dev.matswuuu.world.zone.Polygon;
import dev.matswuuu.world.zone.Sphere;
import dev.matswuuu.world.zone.WorldZone;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.Optional;

/**
 * Creates the world object a description in the config describes and registers it in the map of
 * its world.
 * <p>
 * The world objects of the map library cannot be read from the config: every one of them is bound
 * to a world that only exists once the world has been loaded. So the config describes the object,
 * and it is created here, against the world that was loaded.
 * <p>
 * A virtual object shares the namespace with the points and the zones of the map, so an object
 * whose name the map already uses is left out: replacing the zone of the map would drop it, and
 * adding a second point under that name would make the lookup of the name ambiguous.
 */
@Slf4j
public final class VirtualObjectRegistrar {

    private VirtualObjectRegistrar() {
    }

    /**
     * Registers the object in the map and returns the registered object.
     *
     * @param definition the description of the object
     * @param map        the map of the world the object belongs to
     * @return the registered object, or empty when the name of the object is already taken
     */
    public static Optional<WorldObject> register(WorldObjectDefinition definition, BaseWorld map) {
        World world = map.getWorld();
        return switch (definition) {
            case PointDefinition point -> registerPoint(point, map, world);
            case CubeDefinition cube -> registerZone(map,
                    new Cube(cube.getName(), cube.getTag(), world, cube.getMin(), cube.getMax()));
            case SphereDefinition sphere -> registerZone(map,
                    new Sphere(sphere.getName(), sphere.getTag(), world, sphere.getCenter(), sphere.getRadius()));
            case CylinderDefinition cylinder -> registerZone(map,
                    new Cylinder(cylinder.getName(), cylinder.getTag(), world, cylinder.getBase(),
                            cylinder.getRadius(), cylinder.getHeight()));
            case PolygonDefinition polygon -> registerZone(map,
                    new Polygon(polygon.getName(), polygon.getTag(), world, polygon.getVertices(),
                            polygon.getMinY(), polygon.getMaxY()));
            default -> throw new IllegalStateException("Unexpected value: " + definition);
        };
    }

    private static Optional<WorldObject> registerPoint(PointDefinition definition, BaseWorld map,
                                                       World world) {
        Location location = WorldVectors.toLocation(world, definition.getPosition());
        return Optional.of(map.addPoint(definition.getName(), location, definition.getTag()));
    }

    private static Optional<WorldObject> registerZone(BaseWorld map, WorldZone zone) {
        return Optional.of(map.putZone(zone));
    }

}
