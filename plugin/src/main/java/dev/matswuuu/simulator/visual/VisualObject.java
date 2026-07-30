package dev.matswuuu.simulator.visual;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.Data;

import java.util.*;

@Data
public abstract class VisualObject {

    protected final UUID id = UUID.randomUUID();

    protected Set<UUID> whoCanView = new HashSet<>();
    protected boolean visibleWhenEmpty = true;

    protected Set<UUID> viewers = new HashSet<>();

    public VisualObject() {
    }

    public abstract VisualObjectData serialize(SimulatorPlayer simulatorPlayer);

    public boolean isCanView(UUID playerId) {
        return (whoCanView.isEmpty() && visibleWhenEmpty) || whoCanView.contains(playerId);
    }

    public boolean isViewing(UUID playerId) {
        return viewers.contains(playerId);
    }

    public boolean addViewer(UUID playerId) {
        return viewers.add(playerId);
    }

    public boolean removeViewer(UUID playerId) {
        return viewers.remove(playerId);
    }

    public boolean hasViewer(UUID playerId) {
        return viewers.contains(playerId);
    }

}
