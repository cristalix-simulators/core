package dev.matswuuu.simulator.visual;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.TableUtils;
import dev.matswuuu.simulator.visual.payload.AddVisualObjectsPayload;
import dev.matswuuu.simulator.visual.payload.RemoveVisualObjectsPayload;
import dev.matswuuu.simulator.visual.payload.UpdateVisualObjectsPayload;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class VisualObjectService {

    private final Table<UUID, Long, Set<WorldVisualObject>> worldObjects = HashBasedTable.create();
    private final MessageService messageService;

    public VisualObjectService(MessageService messageService) {
        this.messageService = messageService;
    }

    public Collection<WorldVisualObject> getWorldObjects(Chunk chunk) {
        UUID worldId = chunk.getWorld().getUID();
        long chunkKey = chunk.getChunkKey();
        Set<WorldVisualObject> objects = worldObjects.get(worldId, chunkKey);
        return objects == null ? Collections.emptySet() : objects;
    }

    public Collection<WorldVisualObject> getWorldObjects(Chunk chunk, SimulatorPlayer simulatorPlayer) {
        return getWorldObjects(chunk).stream()
                .filter(visualObject -> visualObject.isCanView(simulatorPlayer.getId()))
                .collect(Collectors.toSet());
    }

    public Collection<WorldVisualObject> getWorldObjects(SimulatorPlayer simulatorPlayer) {
        return worldObjects.values().stream()
                .flatMap(Collection::stream)
                .filter(worldObject -> worldObject.hasViewer(simulatorPlayer.getId()))
                .collect(Collectors.toSet());
    }

    public void addVisualObjects(Collection<? extends VisualObject> visualObjects) {
        Set<SimulatorPlayer> allViewers = new HashSet<>();
        for (VisualObject visualObject : visualObjects) {
            if (visualObject instanceof WorldVisualObject worldObject) {
                UUID worldId = worldObject.getWorldId();
                long chunkKey = worldObject.getChunkKey();
                TableUtils.setAdd(worldObjects, worldId, chunkKey, worldObject);

                allViewers.addAll(worldObject.getChunkViewers());
            } else {
                throw new UnsupportedOperationException();
            }
        }

        addViewers(allViewers, visualObjects);
    }

    public void addVisualObjects(VisualObject... visualObjects) {
        addVisualObjects(Arrays.asList(visualObjects));
    }

    public void removeVisualObjects(Collection<? extends VisualObject> visualObjects) {
        Set<SimulatorPlayer> allViewers = new HashSet<>();
        for (VisualObject visualObject : visualObjects) {
            if (visualObject instanceof WorldVisualObject worldObject) {
                UUID worldId = worldObject.getWorldId();
                long chunkKey = worldObject.getChunkKey();
                TableUtils.collectionRemove(worldObjects, worldId, chunkKey, worldObject);
            } else {
                throw new UnsupportedOperationException();
            }

            visualObject.getViewers().stream()
                    .map(Bukkit::getPlayer)
                    .filter(Objects::nonNull)
                    .map(Player::<SimulatorPlayer>getBungeePlayer)
                    .filter(Objects::nonNull)
                    .forEach(allViewers::add);
        }
        removeViewers(allViewers, visualObjects);
    }

    public void removeVisualObjects(VisualObject... visualObjects) {
        removeVisualObjects(Arrays.asList(visualObjects));
    }

    public void updateVisualObjects(Collection<? extends VisualObject> visualObjects) {
        Set<SimulatorPlayer> allViewers = visualObjects.stream()
                .flatMap(visualObject -> visualObject.getViewers().stream())
                .map(Bukkit::getPlayer)
                .filter(Objects::nonNull)
                .map(Player::<SimulatorPlayer>getBungeePlayer)
                .collect(Collectors.toSet());
        updateViewers(allViewers, visualObjects);
    }

    public void updateVisualObjects(VisualObject... visualObjects) {
        updateVisualObjects(Arrays.asList(visualObjects));
    }

    @SuppressWarnings("unchecked")
    public <T extends VisualObject> Optional<T> getVisualObject(UUID id) {
        return worldObjects.values().stream()
                .flatMap(Collection::stream)
                .filter(worldObject -> worldObject.getId().equals(id))
                .findFirst()
                .map(worldObject -> (T) worldObject);
    }

    public void addViewers(SimulatorPlayer simulatorPlayer, VisualObject... visualObjects) {
        addViewers(simulatorPlayer, Arrays.asList(visualObjects));
    }

    public void addViewers(SimulatorPlayer simulatorPlayer, Collection<? extends VisualObject> visualObjects) {
        addViewers(Set.of(simulatorPlayer), visualObjects);
    }

    public void addViewers(Collection<SimulatorPlayer> simulatorPlayers, VisualObject... visualObjects) {
        addViewers(simulatorPlayers, Arrays.asList(visualObjects));
    }

    public void addViewers(Collection<SimulatorPlayer> simulatorPlayers,
                           Collection<? extends VisualObject> visualObjects) {
        for (SimulatorPlayer simulatorPlayer : simulatorPlayers) {
            if (!simulatorPlayer.isModsLoaded()) continue;

            Set<VisualObjectData> send = visualObjects.stream()
                    .filter(visualObject -> visualObject.isCanView(simulatorPlayer.getId()))
                    .filter(visualObject -> visualObject.addViewer(simulatorPlayer.getId()))
                    .map(visualObject -> visualObject.serialize(simulatorPlayer))
                    .collect(Collectors.toSet());
            if (send.isEmpty()) continue;

            var payload = new AddVisualObjectsPayload(send);
            messageService.send(simulatorPlayer.getPlayer(), "sim:add-vis-objects", payload);
        }
    }

    public void removeViewers(SimulatorPlayer simulatorPlayer, VisualObject... visualObjects) {
        removeViewers(simulatorPlayer, Arrays.asList(visualObjects));
    }

    public void removeViewers(SimulatorPlayer simulatorPlayer, Collection<? extends VisualObject> visualObjects) {
        removeViewers(Set.of(simulatorPlayer), visualObjects);
    }

    public void removeViewers(Collection<SimulatorPlayer> simulatorPlayers, VisualObject... visualObjects) {
        removeViewers(simulatorPlayers, Arrays.asList(visualObjects));
    }

    public void removeViewers(Collection<SimulatorPlayer> simulatorPlayers,
                              Collection<? extends VisualObject> visualObjects) {
        for (SimulatorPlayer simulatorPlayer : simulatorPlayers) {
            if (!simulatorPlayer.isModsLoaded()) continue;

            Set<UUID> send = visualObjects.stream()
                    .filter(visualObject -> visualObject.removeViewer(simulatorPlayer.getId()))
                    .map(VisualObject::getId)
                    .collect(Collectors.toSet());
            if (send.isEmpty()) continue;

            var payload = new RemoveVisualObjectsPayload(send);
            messageService.send(simulatorPlayer.getPlayer(), "sim:rem-vis-objects", payload);
        }
    }

    public void updateViewers(SimulatorPlayer simulatorPlayer,
                              VisualObject... visualObjects) {
        updateViewers(simulatorPlayer, Arrays.asList(visualObjects));
    }

    public void updateViewers(SimulatorPlayer simulatorPlayer,
                              Collection<? extends VisualObject> visualObjects) {
        updateViewers(Set.of(simulatorPlayer), visualObjects);
    }

    public void updateViewers(Collection<SimulatorPlayer> simulatorPlayers,
                              Collection<? extends VisualObject> visualObjects) {
        for (SimulatorPlayer simulatorPlayer : simulatorPlayers) {
            if (!simulatorPlayer.isModsLoaded()) continue;

            Set<VisualObjectData> send = visualObjects.stream()
                    .filter(visualObject -> visualObject.isViewing(simulatorPlayer.getId()))
                    .map(visualObject -> visualObject.serialize(simulatorPlayer))
                    .collect(Collectors.toSet());
            if (send.isEmpty()) continue;

            var payload = new UpdateVisualObjectsPayload(send);
            messageService.send(simulatorPlayer.getPlayer(), "sim:upd-vis-objects", payload);
        }
    }

}
