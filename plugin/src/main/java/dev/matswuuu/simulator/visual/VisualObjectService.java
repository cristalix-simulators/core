package dev.matswuuu.simulator.visual;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import dev.matswuuu.message.MessageService;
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

    public Collection<WorldVisualObject> getWorldObjects(Chunk chunk, VisualViewer visualViewer) {
        return getWorldObjects(chunk).stream()
                .filter(visualObject -> visualObject.isCanView(visualViewer.getId()))
                .collect(Collectors.toSet());
    }

    public Collection<WorldVisualObject> getWorldObjects(VisualViewer visualViewer) {
        return worldObjects.values().stream()
                .flatMap(Collection::stream)
                .filter(worldObject -> worldObject.hasViewer(visualViewer.getId()))
                .collect(Collectors.toSet());
    }

    public void addVisualObjects(Collection<? extends VisualObject> visualObjects) {
        Set<VisualViewer> allViewers = new HashSet<>();
        Set<String> batchKeys = new HashSet<>();
        for (VisualObject visualObject : visualObjects) {
            checkUniqueKey(visualObject, batchKeys);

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

    private void checkUniqueKey(VisualObject visualObject, Set<String> batchKeys) {
        String key = visualObject.getKey();
        if (key == null) return;

        if (!batchKeys.add(key)) {
            throw new IllegalStateException(String.format("Duplicated visual object key '%s'", key));
        }

        getVisualObject(key)
                .filter(registered -> registered != visualObject)
                .ifPresent(registered -> {
                    throw new IllegalStateException(String.format(
                            "Visual object key '%s' is already used by %s", key, registered.getId()
                    ));
                });
    }

    public void removeVisualObjects(Collection<? extends VisualObject> visualObjects) {
        Set<VisualViewer> allViewers = new HashSet<>();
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
                    .map(Player::<VisualViewer>getBungeePlayer)
                    .filter(Objects::nonNull)
                    .forEach(allViewers::add);
        }
        removeViewers(allViewers, visualObjects);
    }

    public void removeVisualObjects(VisualObject... visualObjects) {
        removeVisualObjects(Arrays.asList(visualObjects));
    }

    public void updateVisualObjects(Collection<? extends VisualObject> visualObjects) {
        Set<VisualViewer> allViewers = visualObjects.stream()
                .flatMap(visualObject -> visualObject.getViewers().stream())
                .map(Bukkit::getPlayer)
                .filter(Objects::nonNull)
                .map(Player::<VisualViewer>getBungeePlayer)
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

    @SuppressWarnings("unchecked")
    public <T extends VisualObject> Optional<T> getVisualObject(String key) {
        return worldObjects.values().stream()
                .flatMap(Collection::stream)
                .filter(worldObject -> Objects.equals(worldObject.getKey(), key))
                .findFirst()
                .map(worldObject -> (T) worldObject);
    }

    public void addViewers(VisualViewer visualViewer, VisualObject... visualObjects) {
        addViewers(visualViewer, Arrays.asList(visualObjects));
    }

    public void addViewers(VisualViewer visualViewer, Collection<? extends VisualObject> visualObjects) {
        addViewers(Set.of(visualViewer), visualObjects);
    }

    public void addViewers(Collection<VisualViewer> visualViewers, VisualObject... visualObjects) {
        addViewers(visualViewers, Arrays.asList(visualObjects));
    }

    public void addViewers(Collection<VisualViewer> visualViewers,
                           Collection<? extends VisualObject> visualObjects) {
        for (VisualViewer visualViewer : visualViewers) {
            if (!visualViewer.isModsLoaded()) continue;

            Set<VisualObjectData> send = visualObjects.stream()
                    .filter(visualObject -> visualObject.isCanView(visualViewer.getId()))
                    .filter(visualObject -> visualObject.addViewer(visualViewer.getId()))
                    .map(visualObject -> visualObject.serialize(visualViewer))
                    .collect(Collectors.toSet());
            if (send.isEmpty()) continue;

            var payload = new AddVisualObjectsPayload(send);
            messageService.send(visualViewer.getPlayer(), "sim:add-vis-objects", payload);
        }
    }

    public void removeViewers(VisualViewer visualViewer, VisualObject... visualObjects) {
        removeViewers(visualViewer, Arrays.asList(visualObjects));
    }

    public void removeViewers(VisualViewer visualViewer, Collection<? extends VisualObject> visualObjects) {
        removeViewers(Set.of(visualViewer), visualObjects);
    }

    public void removeViewers(Collection<VisualViewer> visualViewers, VisualObject... visualObjects) {
        removeViewers(visualViewers, Arrays.asList(visualObjects));
    }

    public void removeViewers(Collection<VisualViewer> visualViewers,
                              Collection<? extends VisualObject> visualObjects) {
        for (VisualViewer visualViewer : visualViewers) {
            if (!visualViewer.isModsLoaded()) continue;

            Set<UUID> send = visualObjects.stream()
                    .filter(visualObject -> visualObject.removeViewer(visualViewer.getId()))
                    .map(VisualObject::getId)
                    .collect(Collectors.toSet());
            if (send.isEmpty()) continue;

            var payload = new RemoveVisualObjectsPayload(send);
            messageService.send(visualViewer.getPlayer(), "sim:rem-vis-objects", payload);
        }
    }

    public void updateViewers(VisualViewer visualViewer,
                              VisualObject... visualObjects) {
        updateViewers(visualViewer, Arrays.asList(visualObjects));
    }

    public void updateViewers(VisualViewer visualViewer,
                              Collection<? extends VisualObject> visualObjects) {
        updateViewers(Set.of(visualViewer), visualObjects);
    }

    public void updateViewers(Collection<VisualViewer> visualViewers,
                              Collection<? extends VisualObject> visualObjects) {
        for (VisualViewer visualViewer : visualViewers) {
            if (!visualViewer.isModsLoaded()) continue;

            Set<VisualObjectData> send = visualObjects.stream()
                    .filter(visualObject -> visualObject.isViewing(visualViewer.getId()))
                    .map(visualObject -> visualObject.serialize(visualViewer))
                    .collect(Collectors.toSet());
            if (send.isEmpty()) continue;

            var payload = new UpdateVisualObjectsPayload(send);
            messageService.send(visualViewer.getPlayer(), "sim:upd-vis-objects", payload);
        }
    }

    public void refreshVisualObjects(VisualViewer visualViewer) {
        Collection<WorldVisualObject> viewedObjects = getWorldObjects(visualViewer);
        removeViewers(Set.of(visualViewer), viewedObjects);

        Player player = visualViewer.getPlayer();
        Set<WorldVisualObject> visualObjects = WorldVisualObject.getVisibleChunks(player).stream()
                .flatMap(chunk -> getWorldObjects(chunk, visualViewer).stream())
                .collect(Collectors.toSet());
        addViewers(Set.of(visualViewer), visualObjects);
    }

}
