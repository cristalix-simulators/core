package dev.matswuuu.simulator.visual;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.visual.payload.AddVisualObjectsPayload;
import dev.matswuuu.simulator.visual.payload.RemoveVisualObjectsPayload;
import dev.matswuuu.simulator.visual.payload.UpdateVisualObjectsPayload;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class VisualObjectService {

    private final Multimap<WorldKey, WorldVisualObject> worldObjects = HashMultimap.create();
    private final MessageService messageService;

    public VisualObjectService(MessageService messageService) {
        this.messageService = messageService;
    }

    public Collection<WorldVisualObject> getWorldObjects(Chunk chunk) {
        UUID worldId = chunk.getWorld().getUID();
        long chunkKey = chunk.getChunkKey();
        return worldObjects.get(new WorldKey(worldId, chunkKey));
    }

    public Collection<WorldVisualObject> getWorldObjects(Chunk chunk, VisualViewer visualViewer) {
        return getWorldObjects(chunk).stream()
                .filter(visualObject -> visualObject.isCanView(visualViewer.getId()))
                .collect(Collectors.toSet());
    }

    public Collection<WorldVisualObject> getWorldObjects(VisualViewer visualViewer) {
        return worldObjects.values().stream()
                .filter(worldObject -> worldObject.hasViewer(visualViewer.getId()))
                .collect(Collectors.toSet());
    }

    public void addVisualObjects(Collection<? extends VisualObject> visualObjects) {
        Set<VisualViewer> allViewers = new HashSet<>();
        for (VisualObject visualObject : visualObjects) {
            checkUniqueKey(visualObject);

            if (visualObject instanceof WorldVisualObject worldObject) {
                UUID worldId = worldObject.getWorldId();
                long chunkKey = worldObject.getChunkKey();
                worldObjects.put(new WorldKey(worldId, chunkKey), worldObject);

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

    private void checkUniqueKey(VisualObject visualObject) {
        String key = visualObject.getKey();
        if (key == null) return;

        getVisualObject(key)
                .ifPresent(registered -> {
                    if (registered == visualObject) {
                        throw new IllegalStateException("Visual object is registered twice");
                    }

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
                worldObjects.remove(new WorldKey(worldId, chunkKey), worldObject);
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

    public void moveObject(WorldVisualObject object, Location location) {
        WorldKey prevKey = new WorldKey(object.getWorldId(), object.getChunkKey());
        Set<VisualViewer> prevViewers = object.getViewers().stream()
                .map(Bukkit::getPlayer)
                .filter(Objects::nonNull)
                .map(Player::<VisualViewer>getBungeePlayer)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        worldObjects.remove(prevKey, object);
        object.setLocation(location.clone());

        WorldKey currentKey = new WorldKey(object.getWorldId(), object.getChunkKey());

        worldObjects.put(currentKey, object);

        Set<VisualViewer> currentViewers = object.getChunkViewers().stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Set<UUID> currentViewerIds = currentViewers.stream()
                .map(VisualViewer::getId)
                .collect(Collectors.toSet());

        Set<UUID> prevViewerIds = prevViewers.stream()
                .map(VisualViewer::getId)
                .collect(Collectors.toSet());

        Set<VisualViewer> leaving = prevViewers.stream()
                .filter(viewer -> !currentViewerIds.contains(viewer.getId()))
                .collect(Collectors.toSet());

        Set<VisualViewer> entering = currentViewers.stream()
                .filter(viewer -> !prevViewerIds.contains(viewer.getId()))
                .collect(Collectors.toSet());

        Set<VisualViewer> staying = currentViewers.stream()
                .filter(viewer -> prevViewerIds.contains(viewer.getId()))
                .collect(Collectors.toSet());

        removeViewers(leaving, object);
        addViewers(entering, object);
        updateViewers(staying, List.of(object));
    }

    @SuppressWarnings("unchecked")
    public <T extends VisualObject> Optional<T> getVisualObject(UUID id) {
        return worldObjects.values().stream()
                .filter(worldObject -> worldObject.getId().equals(id))
                .findFirst()
                .map(worldObject -> (T) worldObject);
    }

    @SuppressWarnings("unchecked")
    public <T extends VisualObject> Optional<T> getVisualObject(String key) {
        return worldObjects.values().stream()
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

    private record WorldKey(UUID worldId, long chunkKey) {

    }

}
