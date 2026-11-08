package dev.matswuuu.simulator.game;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.GenericUtils;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.stream.Collectors;

public class GameObjectService {

    private final Map<Class<?>, GameObjectFactory<?, ?>> factories = new HashMap<>();
    private final Set<GameObjectProvider> providers = new HashSet<>();
    private final Map<String, GameObjectDefinition<?>> configDefinitions = new HashMap<>();

    public GameObjectService() {

    }

    private void cacheDefinitions(Collection<? extends GameObjectDefinition<?>> definitions) {
        for (GameObjectDefinition<?> property : definitions) {
            String name = property.getName();
            if (configDefinitions.containsKey(name)) {
                throw new IllegalStateException("Duplicate definitions name: %s".formatted(name));
            }
            configDefinitions.put(name, property);
        }
    }

    public void registerFactory(GameObjectFactory<?, ?> factory) {
        factories.put(factory.getDefinitionType(), factory);
    }

    public void registerConfig(ConfigSupplier<? extends GameObjectConfig> config) {
        cacheDefinitions(config.get().getDefinitions());
        config.onReload(
                oldConfig -> {
                    var definitions = oldConfig.getDefinitions();
                    for (GameObjectDefinition<?> definition : definitions) {
                        configDefinitions.remove(definition.getName());
                    }
                },
                newConfig -> cacheDefinitions(newConfig.getDefinitions())
        );
    }

    public void registerProvider(GameObjectProvider provider) {
        providers.add(provider);
    }

    @SuppressWarnings("unchecked")
    public <P, T extends GameObject> GameObjectFactory<P, T> getFactory(P properties) {
        Class<?> objectClass = properties.getClass();
        return factories.entrySet().stream()
                .filter(entry -> entry.getKey().isInstance(properties))
                .min(Comparator.comparingInt(entry ->
                        GenericUtils.inheritanceDistance(objectClass, entry.getKey())))
                .map(e -> ((GameObjectFactory<P, T>) e.getValue()))
                .orElseThrow(() -> new IllegalArgumentException(
                        "No game object factory for properties: %s".formatted(properties.getClass().getName())));
    }

    /**
     * @return every definition, both from registered configs and from registered providers
     */
    public List<GameObjectDefinition<?>> getAllDefinitions() {
        List<GameObjectDefinition<?>> definitions = new ArrayList<>(configDefinitions.values());
        for (GameObjectProvider provider : providers) {
            definitions.addAll(provider.getDefinitions());
        }
        return definitions;
    }

    private GameObjectDefinition<?> findDefinition(String name) {
        GameObjectDefinition<?> definition = configDefinitions.get(name);
        if (definition != null) {
            return definition;
        }
        for (GameObjectProvider provider : providers) {
            for (GameObjectDefinition<?> providedDefinition : provider.getDefinitions()) {
                if (providedDefinition.getName().equals(name)) {
                    return providedDefinition;
                }
            }
        }
        return null;
    }

    @NotNull
    @SuppressWarnings("unchecked")
    public <T extends GameObject, P extends GameObjectDefinition<? extends T>> P requireDefinition(String name) {
        GameObjectDefinition<?> definition = findDefinition(name);
        if (definition == null) {
            throw new IllegalStateException("No definition for name: %s".formatted(name));
        }
        return (P) definition;
    }

    @SuppressWarnings("unchecked")
    public <T extends GameObject, P extends GameObjectDefinition<? extends T>> Optional<P> getDefinition(String name) {
        return Optional.ofNullable((P) findDefinition(name));
    }

    public boolean hasDefinition(String name) {
        return findDefinition(name) != null;
    }

    /**
     * @return names of every configured game object, for command completion
     */
    public Set<String> getDefinitionNames() {
        return getAllDefinitions().stream()
                .map(GameObjectDefinition::getName)
                .collect(Collectors.toUnmodifiableSet());
    }

    public <T extends GameObject, P extends GameObjectDefinition<? extends T>> Set<P> getAllDefinitions(Class<P> definitionClass) {
        return getAllDefinitions().stream()
                .filter(definitionClass::isInstance)
                .map(definitionClass::cast)
                .collect(Collectors.toSet());
    }

    public <P, T extends GameObject> T create(P properties) {
        return this.<P, T>getFactory(properties).create(properties);
    }

    public <T extends GameObject, P extends GameObjectDefinition<? extends T>> T create(String name,
                                                                                         SimulatorPlayer player) {
        P definition = requireDefinition(name);
        return create(definition, player);
    }

    public <T extends GameObject, P extends GameObjectDefinition<T>> T create(String name) {
        P definition = requireDefinition(name);
        return create(definition);
    }

    public <P, T extends GameObject> T create(P properties, SimulatorPlayer player) {
        return this.<P, T>getFactory(properties).create(properties, player);
    }

    public <T extends GameObject, P extends GameObjectDefinition<T>> void normalize(P definition, T object) {
        this.<P, T>getFactory(definition).normalize(definition, object);
    }

    public <T extends GameObject, P extends GameObjectDefinition<T>> void normalize(T object) {
        String name = object.getName();
        this.<T, P>getDefinition(name).ifPresent(definition -> normalize(definition, object));
    }

    public <T extends GameObject> void normalize(Collection<T> objects) {
        for (T object : objects) {
            normalize(object);
        }
    }

}
