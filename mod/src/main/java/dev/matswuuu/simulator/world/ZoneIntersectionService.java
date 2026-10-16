package dev.matswuuu.simulator.world;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.world.payload.WorldZonesPayload;
import dev.matswuuu.simulator.world.payload.ZoneData;
import dev.matswuuu.simulator.world.payload.ZoneTransitionPayload;
import dev.xdark.clientapi.entity.EntityPlayerSP;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;
import lombok.Getter;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Client-side zone checking.
 *
 * <p>The server pushes every zone of the current world on world change; this tracker checks the
 * player position against them every tick and reports enter/exit deltas back. Reports are claims,
 * not facts: the server re-checks the player's actual location before acting on them.
 */
public class ZoneIntersectionService implements Bean {

    private String worldId;
    @Getter
    private List<ZoneData> zones = Collections.emptyList();
    @Getter
    private final Set<String> insideZones = new HashSet<>();

    @Override
    public void init() {
        MessageService.registerListener(
                WorldZonesPayload.class, WorldZonesPayload.CHANNEL,
                this::onZones
        );
        Enginex.registerEvent(GameTickPre.class, event -> checkZones());
    }

    private void onZones(WorldZonesPayload payload) {
        this.worldId = payload.getWorldId();
        this.zones = payload.getZones() == null
                ? Collections.emptyList()
                : payload.getZones();
        insideZones.clear();
        checkZones();
    }

    private void checkZones() {
        if (worldId == null || zones.isEmpty()) {
            return;
        }
        if (Enginex.getWorld() == null) {
            return;
        }
        EntityPlayerSP player = Enginex.getPlayer();
        if (player == null) {
            return;
        }

        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();

        Set<String> current = new HashSet<>();
        for (ZoneData zone : zones) {
            if (zone.getName() == null) {
                continue;
            }
            if (zone.contains(x, y, z)) {
                current.add(zone.getName());
            }
        }

        for (String zoneName : current) {
            if (!insideZones.contains(zoneName)) {
                sendTransition(zoneName, true);
            }
        }
        for (String zoneName : insideZones) {
            if (!current.contains(zoneName)) {
                sendTransition(zoneName, false);
            }
        }

        insideZones.clear();
        insideZones.addAll(current);
    }

    private void sendTransition(String zoneName, boolean entered) {
        MessageService.get().sendJson(
                ZoneTransitionPayload.CHANNEL,
                new ZoneTransitionPayload(worldId, zoneName, entered)
        );
    }

}
