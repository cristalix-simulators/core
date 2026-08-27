package dev.matswuuu.simulator.event.booster;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.event.arena.EventArena;
import dev.matswuuu.simulator.event.arena.GameState;
import dev.matswuuu.simulator.event.booster.config.BoosterConfig;
import dev.matswuuu.simulator.event.booster.config.BoosterDefinition;
import dev.matswuuu.simulator.event.booster.config.BoosterRewardDefinition;
import dev.matswuuu.simulator.event.booster.handler.BoosterHandler;
import dev.matswuuu.simulator.event.player.EventPlayer;
import dev.matswuuu.simulator.event.world.EventWorld;
import dev.matswuuu.simulator.event.world.EventWorldService;
import dev.matswuuu.simulator.util.ModelDisplayUtils;
import dev.matswuuu.simulator.util.RandomUtils;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.matswuuu.world.WorldPoint;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
public class BoosterService {

    private final EventArena<?> arena;
    private final ConfigSupplier<BoosterConfig> boosterConfig;

    private final Map<String, BoosterHandler<?, ?>> handlers = new HashMap<>();
    private final List<Location> spawnPoints = new ArrayList<>();
    private final List<Booster> activeBoosters = new ArrayList<>();

    public BoosterService(EventArena<?> arena,
                          EventWorldService worldService,
                          ConfigSupplier<BoosterConfig> boosterConfig) {
        this.arena = arena;
        this.boosterConfig = boosterConfig;

        BoosterConfig config = boosterConfig.get();
        loadSpawnPoints(worldService, config);

        long spawnIntervalTicks = Math.max(20, config.getSpawnInterval().toMillis() / 50);
        arena.getContext().every(20, _ -> checkIntersections());
        arena.getContext().every(spawnIntervalTicks, _ -> trySpawn());
    }

    public void registerHandler(BoosterHandler<?, ?> handler) {
        handlers.put(handler.getType(), handler);
    }


    private void loadSpawnPoints(EventWorldService worldService, BoosterConfig config) {
        for (EventWorld world : worldService.getWorlds()) {
            for (WorldPoint point : world.getMap().getPoints(config.getSpawnPoint())) {
                spawnPoints.add(point.getAdjustedLocation());
            }
        }
    }

    private void trySpawn() {
        if (arena.getGameState() != GameState.STARTED) return;

        int maxActiveBoosters = boosterConfig.get().getMaxActiveBoosters();
        if (maxActiveBoosters != -1 && activeBoosters.size() >= maxActiveBoosters) return;

        List<Location> freePoints = spawnPoints.stream()
                .filter(point -> activeBoosters.stream().noneMatch(booster -> booster.location().equals(point)))
                .toList();
        if (freePoints.isEmpty()) return;

        Location point = RandomUtils.choice(freePoints);
        BoosterDefinition definition = RandomUtils.choice(boosterConfig.get().getBoosters());

        Booster booster = spawn(point, definition);
        activeBoosters.add(booster);
        log.info("Spawned booster '{}' at {}, {}, {}", booster.id(), point.getX(), point.getY(), point.getZ());
    }

    private Booster spawn(Location location, BoosterDefinition definition) {
        ArmorStand entity = location.getWorld().spawn(location, ArmorStand.class);
        entity.setInvulnerable(true);
        entity.setCanMove(false);
        entity.setCanTick(false);
        entity.setSmall(true);
        entity.setVisible(false);
        ModelDisplayUtils.applyModel(entity, definition.getModelDisplay());
        return new Booster(definition.getId(), location, entity, definition.getReward());
    }

    private void checkIntersections() {
        if (arena.getGameState() != GameState.STARTED) return;

        double radius = boosterConfig.get().getPickupRadius();
        double radiusSquared = radius * radius;
        for (EventPlayer eventPlayer : arena.getEventPlayers()) {
            if (!eventPlayer.isAlive()) continue;

            Player player = eventPlayer.getPlayer();
            for (Booster booster : List.copyOf(activeBoosters)) {
                if (!isWithinRadius(player.getLocation(), booster.location(), radiusSquared)) continue;
                pickup(eventPlayer, booster);
            }
        }
    }

    private boolean isWithinRadius(Location playerLocation, Location boosterLocation, double radiusSquared) {
        return playerLocation.getWorld() == boosterLocation.getWorld()
                && playerLocation.distanceSquared(boosterLocation) <= radiusSquared;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private void pickup(EventPlayer eventPlayer, Booster booster) {
        BoosterRewardDefinition rewardDefinition = booster.reward();
        BoosterHandler<?, ?> handler = handlers.get(rewardDefinition.getType());
        if (handler == null) {
            log.warn("No booster handler registered for type '{}'", rewardDefinition.getType());
            return;
        }

        activeBoosters.remove(booster);
        booster.remove();
        ((BoosterHandler) handler).apply(eventPlayer, rewardDefinition);
        log.info("Player '{}' picked up booster '{}'", eventPlayer.getPlayer().getName(), booster.id());
    }

}
