package dev.matswuuu.simulator.jackson;

import tools.jackson.databind.BeanDescription;
import tools.jackson.databind.DeserializationConfig;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.deser.ValueDeserializerModifier;

import java.util.List;

public final class CompositeDeserializerModifier extends ValueDeserializerModifier {

    private final List<ValueDeserializerModifier> modifiers;

    public CompositeDeserializerModifier(ValueDeserializerModifier... modifiers) {
        this.modifiers = List.of(modifiers);
    }

    @Override
    public ValueDeserializer<?> modifyDeserializer(DeserializationConfig config,
                                                   BeanDescription.Supplier beanDesc,
                                                   ValueDeserializer<?> deserializer) {
        ValueDeserializer<?> result = deserializer;

        for (ValueDeserializerModifier modifier : modifiers) {
            result = modifier.modifyDeserializer(
                    config,
                    beanDesc,
                    result
            );
        }

        return result;
    }

}