package dev.matswuuu.simulator.world.zone;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.Getter;

import java.util.*;

@Getter
public abstract class ZoneIntersectionListener<T extends SimulatorPlayer> {

    private final Set<UUID> playersInZone = new HashSet<>();

    public ZoneIntersectionListener() {

    }

    public abstract String getZoneName();

    public abstract boolean isIntersecting(T simulatorPlayer);

    public abstract void onEnter(T simulatorPlayer);

    public abstract void onExit(T simulatorPlayer);

}
