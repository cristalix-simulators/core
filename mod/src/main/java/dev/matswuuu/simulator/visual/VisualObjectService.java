package dev.matswuuu.simulator.visual;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.TypeRegistry;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.payload.AddVisualObjectsPayload;
import dev.matswuuu.simulator.visual.payload.RemoveVisualObjectsPayload;
import dev.matswuuu.simulator.visual.payload.UpdateVisualObjectsPayload;
import gg.cristalix.enginex.Enginex;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class VisualObjectService implements Bean {

    private final TypeRegistry<VisualObjectData> registry = new TypeRegistry<>(VisualObjectData.class);
    private final Map<String, VisualManager<?, ?>> managers = new HashMap<>();

    @Override
    public void init() {
        MessageUtils.registerDeserializer(registry);

        MessageService.registerListener(
                AddVisualObjectsPayload.class, "sim:add-vis-objects",
                this::addVisualObjects
        );
        MessageService.registerListener(
                RemoveVisualObjectsPayload.class, "sim:rem-vis-objects",
                this::removeVisualObjects
        );
        MessageService.registerListener(
                UpdateVisualObjectsPayload.class, "sim:upd-vis-objects",
                this::updateVisualObjects
        );
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void addVisualObjects(AddVisualObjectsPayload payload) {
        Set<VisualObjectData> objects = payload.getObjects();
        for (VisualObjectData object : objects) {
            String type = object.getType();
            VisualManager visualManager = getManager(type);
            VisualObject existingObject = visualManager.getVisualObject(object.getId());
            if (existingObject != null) {
                visualManager.remove(existingObject);
            }

            visualManager.add(object);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void removeVisualObjects(RemoveVisualObjectsPayload payload) {
        Set<UUID> ids = payload.getObjectIds();
        for (UUID id : ids) {
            for (VisualManager manager : managers.values()) {
                VisualObject visualObject = manager.getVisualObject(id);
                if (visualObject != null) {
                    manager.remove(visualObject);
                    break;
                }
            }
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void updateVisualObjects(UpdateVisualObjectsPayload payload) {
        Set<VisualObjectData> objects = payload.getObjects();
        for (VisualObjectData object : objects) {
            for (VisualManager manager : managers.values()) {
                VisualObject visualObject = manager.getVisualObject(object.getId());
                if (visualObject != null) {
                    manager.update(visualObject, object);
                    break;
                }
            }
        }
    }

    public void registerManager(VisualManager<?, ?> manager) {
        managers.put(manager.getType(), manager);
    }

    public VisualManager<?, ?> getManager(String type) {
        return managers.get(type);
    }

    public <T extends VisualObjectData> void registerVisualType(String type, Class<T> visualObjectClass) {
        registry.registerSubtype(type, visualObjectClass);
    }

}
