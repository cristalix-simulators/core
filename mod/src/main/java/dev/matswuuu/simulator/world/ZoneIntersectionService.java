package dev.matswuuu.simulator.world;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.world.payload.WorldZonesPayload;
import dev.matswuuu.simulator.world.payload.ZoneData;
import dev.matswuuu.simulator.world.payload.ZoneTransitionPayload;
import dev.matswuuu.simulator.world.payload.ZoneUpdatePayload;
import dev.xdark.clientapi.entity.EntityPlayerSP;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * Client-side zone checking.
 *
 * <p>The server pushes every zone of the current world on world change, plus incremental updates
 * when zones are registered or unregistered at runtime; this tracker checks the player position
 * against them every tick and reports enter/exit deltas back. Reports are claims,
 * not facts: the server re-checks the player's actual location before acting on them.
 */
public class ZoneIntersectionService implements Bean {

    // Copy-on-write: the collections are never mutated after publication, only swapped, so the
    // tick thread and the getters can iterate them while a message callback replaces them.
    private volatile String worldId;
    @Getter
    private volatile List<ZoneData> zones = Collections.emptyList();
    @Getter
    private volatile Set<String> insideZones = Collections.emptySet();

    @Override
    public void init() {
        MessageService.registerListener(
                WorldZonesPayload.class, WorldZonesPayload.CHANNEL,
                this::onZones
        );
        MessageService.registerListener(
                ZoneUpdatePayload.class, ZoneUpdatePayload.CHANNEL,
                this::onZoneUpdate
        );
        Enginex.registerEvent(GameTickPre.class, event -> checkZones());
    }

    private synchronized void onZones(WorldZonesPayload payload) {
        this.worldId = payload.getWorldId();
        this.zones = payload.getZones() == null
                ? Collections.<ZoneData>emptyList()
                : Collections.unmodifiableList(new ArrayList<ZoneData>(payload.getZones()));
        this.insideZones = Collections.emptySet();
        checkZones();
    }

    /**
     * Applies an incremental zone change for the current world.
     *
     * <p>Removed zones are dropped without reporting an exit, since the server already handled
     * it. Added zones replace a tracked zone with the same name or are appended.
     */
    private synchronized void onZoneUpdate(ZoneUpdatePayload payload) {
        if (worldId == null || !worldId.equals(payload.getWorldId())) {
            return;
        }

        List<ZoneData> updatedZones = new ArrayList<ZoneData>(zones);
        Set<String> updatedInsideZones = new HashSet<String>(insideZones);
        if (payload.getRemoved() != null) {
            for (String zoneName : payload.getRemoved()) {
                removeZone(updatedZones, zoneName);
                updatedInsideZones.remove(zoneName);
            }
        }
        if (payload.getAdded() != null) {
            for (ZoneData zone : payload.getAdded()) {
                if (zone == null || zone.getName() == null) {
                    continue;
                }
                replaceOrAddZone(updatedZones, zone);
            }
        }
        this.zones = Collections.unmodifiableList(updatedZones);
        this.insideZones = Collections.unmodifiableSet(updatedInsideZones);
        checkZones();
    }

    private static void replaceOrAddZone(List<ZoneData> zones, ZoneData zone) {
        for (int i = 0; i < zones.size(); i++) {
            if (zone.getName().equals(zones.get(i).getName())) {
                zones.set(i, zone);
                return;
            }
        }
        zones.add(zone);
    }

    private static void removeZone(List<ZoneData> zones, String zoneName) {
        if (zoneName == null) {
            return;
        }
        Iterator<ZoneData> iterator = zones.iterator();
        while (iterator.hasNext()) {
            if (zoneName.equals(iterator.next().getName())) {
                iterator.remove();
            }
        }
    }

    /**
     * Synchronized with the payload handlers so a tick cannot publish an {@code insideZones}
     * computed from zones an update has just replaced.
     */
    private synchronized void checkZones() {
        String worldId = this.worldId;
        List<ZoneData> zones = this.zones;
        Set<String> insideZones = this.insideZones;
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
                sendTransition(worldId, zoneName, true);
            }
        }
        for (String zoneName : insideZones) {
            if (!current.contains(zoneName)) {
                sendTransition(worldId, zoneName, false);
            }
        }

        if (!current.equals(insideZones)) {
            this.insideZones = Collections.unmodifiableSet(current);
        }
    }

    private void sendTransition(String worldId, String zoneName, boolean entered) {
        MessageService.get().sendJson(
                ZoneTransitionPayload.CHANNEL,
                new ZoneTransitionPayload(worldId, zoneName, entered)
        );
    }

}
