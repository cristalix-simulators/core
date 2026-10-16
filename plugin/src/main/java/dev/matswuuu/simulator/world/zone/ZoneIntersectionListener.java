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

    public abstract String getZoneName();

    public abstract void onEnter(T simulatorPlayer);

    public abstract void onExit(T simulatorPlayer);

    public boolean isIntersecting(T simulatorPlayer) {
        return zone.contains(simulatorPlayer.getPlayer());
    }

}
