package dev.matswuuu.simulator.util;

import lombok.experimental.UtilityClass;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationConfig;
import tools.jackson.databind.introspect.AnnotatedClass;
import tools.jackson.databind.introspect.AnnotatedClassResolver;
import tools.jackson.databind.jsontype.NamedType;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Resolves Jackson polymorphic type ids ({@code @JsonSubTypes}, {@code @JsonTypeName},
 * mixins and subtypes registered on the mapper) for concrete classes.
 */
@UtilityClass
public class JsonTypeUtils {

    public String requireTypeName(ObjectMapper objectMapper, Object object) {
        return requireTypeName(objectMapper, object.getClass());
    }

    public String requireTypeName(ObjectMapper objectMapper, Class<?> clazz) {
        return findTypeName(objectMapper, clazz)
                .orElseThrow(() -> new IllegalStateException("Cannot determine json type name of %s".formatted(clazz)));
    }

    public Optional<String> findTypeName(ObjectMapper objectMapper, Object object) {
        return findTypeName(objectMapper, object.getClass());
    }

    /**
     * Walks the class hierarchy of {@code clazz} and returns the type id under which
     * {@code clazz} is registered as a subtype of the nearest polymorphic ancestor.
     */
    public Optional<String> findTypeName(ObjectMapper objectMapper, Class<?> clazz) {
        SerializationConfig config = objectMapper.serializationConfig();

        Deque<Class<?>> queue = new ArrayDeque<>();
        Set<Class<?>> visited = new HashSet<>();
        queue.add(clazz);

        while (!queue.isEmpty()) {
            Class<?> current = queue.poll();
            if (current == Object.class || !visited.add(current)) continue;

            AnnotatedClass annotated = AnnotatedClassResolver.resolveWithoutSuperTypes(config, current, config);
            Collection<NamedType> subtypes = config.getSubtypeResolver()
                    .collectAndResolveSubtypesByTypeId(config, annotated);
            for (NamedType subtype : subtypes) {
                if (subtype.getType() == clazz && subtype.hasName()) {
                    return Optional.of(subtype.getName());
                }
            }

            Class<?> superclass = current.getSuperclass();
            if (superclass != null) queue.add(superclass);
            queue.addAll(List.of(current.getInterfaces()));
        }

        return Optional.empty();
    }

}
