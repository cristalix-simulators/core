package dev.matswuuu.simulator.visual;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.Data;
import net.minecraft.server.v1_12_R1.*;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.craftbukkit.v1_12_R1.CraftWorld;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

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
        return whoCanView.isEmpty() && visibleWhenEmpty || whoCanView.contains(playerId);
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
