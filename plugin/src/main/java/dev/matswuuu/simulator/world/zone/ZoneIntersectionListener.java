package dev.matswuuu.simulator.world.zone;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.world.zone.WorldZone;
import lombok.Getter;

import java.util.*;

@Getter
public abstract class ZoneIntersectionListener<T extends SimulatorPlayer> {

    private final Set<UUID> playersInZone = new HashSet<>();
    protected final WorldZone zone;

    public ZoneIntersectionListener(WorldZone zone) {
        this.zone = zone;
    }

    /**
     * The name identifying this listener's zone on the wire and in the registry.
     *
     * <p>Must be non-null and unique among registered listeners;
     * {@link ZoneIntersectionService#addListener} throws otherwise.
     */
    public abstract String getZoneName();

    public abstract void onEnter(T simulatorPlayer);

    public abstract void onExit(T simulatorPlayer);

    public boolean isIntersecting(T simulatorPlayer) {
        return zone.contains(simulatorPlayer.getPlayer());
    }

    /**
     * Whether the zone exists for the given player at all, e.g. a token only its owner can collect.
     *
     * <p>Players this returns {@code false} for never receive the zone on their client, and any
     * transition they report for it is rejected by the server. Visible to everyone by default.
     */
    public boolean isVisibleTo(T simulatorPlayer) {
        return true;
    }

}
