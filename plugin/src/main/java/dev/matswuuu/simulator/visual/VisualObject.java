package dev.matswuuu.simulator.visual;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.*;

@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@Data
public abstract class VisualObject {

    @EqualsAndHashCode.Include
    protected final UUID id = UUID.randomUUID();

    protected String key;

    protected Set<UUID> whoCanView = new HashSet<>();
    protected boolean visibleWhenEmpty = true;
    protected boolean hidden;

    protected Set<UUID> viewers = new HashSet<>();

    public VisualObject() {
    }

    public abstract VisualObjectData serialize(VisualViewer visualViewer);

    public boolean isCanView(UUID playerId) {
        return !hidden && ((whoCanView.isEmpty() && visibleWhenEmpty) || whoCanView.contains(playerId));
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
