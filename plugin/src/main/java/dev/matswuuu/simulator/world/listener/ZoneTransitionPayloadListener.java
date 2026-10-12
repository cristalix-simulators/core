package dev.matswuuu.simulator.world.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.simulator.world.payload.ZoneTransitionPayload;
import dev.matswuuu.simulator.world.zone.ZoneIntersectionService;
import dev.matswuuu.world.zone.WorldZone;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

/**
 * Accepts client-reported zone transitions after re-checking them on the server.
 *
 * <p>The client is never authoritative: every report is verified against the player's actual
 * location and current world, and anything mismatched is dropped. Verified transitions are
 * dispatched to the intersection listeners, which guard them once more via
 * {@code isIntersecting} before firing.
 */
@Slf4j
public class ZoneTransitionPayloadListener implements PayloadListener<ZoneTransitionPayload> {

    private final SimulatorWorldService worldService;
    private final ZoneIntersectionService zoneIntersectionService;

    public ZoneTransitionPayloadListener(SimulatorWorldService worldService,
                                         ZoneIntersectionService zoneIntersectionService) {
        this.worldService = worldService;
        this.zoneIntersectionService = zoneIntersectionService;
    }

    @Override
    public @NotNull String getChannel() {
        return ZoneTransitionPayload.CHANNEL;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull ZoneTransitionPayload payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        SimulatorWorld simulatorWorld = worldService.getWorld(payload.getWorldId()).orElse(null);
        if (simulatorWorld == null) {
            log.warn("Rejected zone transition for unknown world. playerId={}, worldId={}, zoneName={}",
                    player.getUniqueId(), payload.getWorldId(), payload.getZoneName());
            return;
        }

        SimulatorWorld currentWorld = simulatorPlayer.getCurrentWorld();
        if (currentWorld == null || !simulatorWorld.getId().equals(currentWorld.getId())) {
            log.warn("Rejected zone transition for wrong world. playerId={}, worldId={}, currentWorldId={}, zoneName={}",
                    player.getUniqueId(), payload.getWorldId(),
                    currentWorld == null ? null : currentWorld.getId(), payload.getZoneName());
            return;
        }

        WorldZone zone = simulatorWorld.getMap().getZone(payload.getZoneName()).orElse(null);
        if (zone == null) {
            log.warn("Rejected zone transition for unknown zone. playerId={}, worldId={}, zoneName={}",
                    player.getUniqueId(), payload.getWorldId(), payload.getZoneName());
            return;
        }

        boolean inside = zone.contains(player.getLocation());
        if (inside != payload.isEntered()) {
            log.warn("Rejected zone transition failing the guard. playerId={}, worldId={}, zoneName={}, entered={}, inside={}",
                    player.getUniqueId(), payload.getWorldId(), payload.getZoneName(),
                    payload.isEntered(), inside);
            return;
        }

        zoneIntersectionService.handleTransition(simulatorPlayer, payload.getZoneName(), payload.isEntered());
        log.info("Accepted zone transition. playerId={}, worldId={}, zoneName={}, entered={}",
                player.getUniqueId(), payload.getWorldId(), payload.getZoneName(), payload.isEntered());
    }

}
