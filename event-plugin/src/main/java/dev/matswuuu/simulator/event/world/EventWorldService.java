package dev.matswuuu.simulator.event.world;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.event.arena.EventArena;
import dev.matswuuu.simulator.event.world.config.EventWorldConfig;
import dev.matswuuu.simulator.world.GameWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.simulator.world.WorldLoader;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.WorldPoint;
import org.bukkit.Location;

import java.util.*;
import java.util.stream.Collectors;

public class EventWorldService {

    private final List<EventWorld> worlds = new ArrayList<>();
    private final List<Location> spawnLocations = new ArrayList<>();

    private final EventArena<?> arena;
    private final WorldLoader worldLoader;
    private final ConfigSupplier<EventWorldConfig> worldConfig;

    private int nextSpawnIndex;

    public EventWorldService(EventArena<?> arena,
                             WorldLoader worldLoader,
                             ConfigSupplier<EventWorldConfig> worldConfig) {
        this.arena = arena;
        this.worldLoader = worldLoader;
        this.worldConfig = worldConfig;
        loadWorlds(worldConfig.get());
    }

    private void loadWorlds(EventWorldConfig worldConfig) {
        worldLoader.loadWorlds(worldConfig.getWorlds(), (_, map, worldDefinition) -> {
            EventWorld eventWorld = EventWorld.builder()
                    .map(map)
                    .constantTime(worldDefinition.getConstantTime())
                    .build();
            worlds.add(eventWorld);
            arena.addWorld(map.getWorld());
            loadSpawnPoints(map);
        });

        Collections.shuffle(worlds);
        arena.setSpawnLocation(requireLocation("arena-spawn"));
    }

    public Collection<EventWorld> getWorlds() {
        return Collections.unmodifiableCollection(worlds);
    }

    public Location requireLocation(String location) {
        Set<BaseWorld> maps = getWorlds().stream()
                .map(GameWorld::getMap)
                .collect(Collectors.toSet());
        return SimulatorWorldService.requireLocation(maps, location);
    }

    private void loadSpawnPoints(BaseWorld map) {
        for (WorldPoint point : map.getPoints(worldConfig.get().getSpawnPoint())) {
            spawnLocations.add(point.getAdjustedLocation());
        }
    }

    public Location getNextSpawnLocation() {
        if (nextSpawnIndex == spawnLocations.size()) {
            nextSpawnIndex = 0;
        }
        return spawnLocations.get(nextSpawnIndex++);
    }

}
