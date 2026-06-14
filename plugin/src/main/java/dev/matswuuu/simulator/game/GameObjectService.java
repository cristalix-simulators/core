package dev.matswuuu.simulator.game;

import dev.matswuuu.config.ConfigSupplier;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class GameObjectService {

    private final Map<Class<?>, GameObjectFactory<?, ?>> factories = new HashMap<>();
    private final Map<String, GameObjectDefinition<?>> allProperties = new HashMap<>();

    public GameObjectService() {

    }

    private void cacheConfig(GameObjectConfig config) {
        var properties = config.getDefinitions();
        if (properties == null) return;

        for (GameObjectDefinition<?> property : properties) {
            String name = property.getName();
            if (allProperties.containsKey(name)) {
                throw new IllegalStateException("Duplicate properties name: " + name);
            }
            allProperties.put(name, property);
        }
    }

    public void registerFactory(GameObjectFactory<?, ?> factory) {
        factories.put(factory.getDefinitionType(), factory);
    }

    public void registerConfig(ConfigSupplier<? extends GameObjectConfig> config) {
        cacheConfig(config.get());
        config.onReload(
                oldConfig -> {
                    var properties = oldConfig.getDefinitions();
                    if (properties == null) return;
                    for (GameObjectDefinition<?> property : properties) {
                        allProperties.remove(property.getName());
                    }
                },
                this::cacheConfig
        );
    }

    @SuppressWarnings("unchecked")
    public <P, T extends GameObject> GameObjectFactory<P, T> getFactory(P properties) {
        for (Map.Entry<Class<?>, GameObjectFactory<?, ?>> entry : factories.entrySet()) {
            if (entry.getKey().isInstance(properties)) {
                return (GameObjectFactory<P, T>) entry.getValue();
            }
        }

        throw new IllegalArgumentException("No game object factory for properties: " + properties.getClass().getName());
    }

    @SuppressWarnings("unchecked")
    public <T extends GameObject, P extends GameObjectDefinition<? extends T>> P getProperties(String name) {
        return (P) allProperties.get(name);
    }

    public <T extends GameObject, P extends GameObjectDefinition<? extends T>> Set<P> getAllProperties(Class<P> propertiesClass) {
        return allProperties.values().stream()
                .filter(propertiesClass::isInstance)
                .map(propertiesClass::cast)
                .collect(Collectors.toSet());
    }

    public <P, T extends GameObject> T create(P properties) {
        return this.<P, T>getFactory(properties).create(properties);
    }

    public <T extends GameObject, P extends GameObjectDefinition<T>> T create(String name) {
        P properties = getProperties(name);
        if (properties == null) {
            throw new IllegalStateException("No game object properties for: " + name);
        }
        return create(properties);
    }

    public <T extends GameObject, P extends GameObjectDefinition<T>> void normalize(P properties, T object) {
        this.<P, T>getFactory(properties).normalize(properties, object);
    }

    public <T extends GameObject, P extends GameObjectDefinition<T>> void normalize(Collection<T> objects) {
        for (T object : objects) {
            P properties = getProperties(object.getName());
            normalize(properties, object);
        }
    }

}
