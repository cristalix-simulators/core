package dev.matswuuu.simulator.jackson;

import tools.jackson.databind.BeanDescription;
import tools.jackson.databind.SerializationConfig;
import tools.jackson.databind.introspect.BeanPropertyDefinition;
import tools.jackson.databind.ser.BeanPropertyWriter;
import tools.jackson.databind.ser.ValueSerializerModifier;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class BackingFieldSerializerModifier extends ValueSerializerModifier {

    @Override
    public List<BeanPropertyWriter> changeProperties(SerializationConfig config,
                                                     BeanDescription.Supplier beanDesc,
                                                     List<BeanPropertyWriter> beanProperties) {
        BeanDescription description = beanDesc.get();
        Set<String> fields = description.findProperties().stream()
                .filter(BeanPropertyDefinition::hasField)
                .map(BeanPropertyDefinition::getName)
                .collect(Collectors.toSet());
        beanProperties.removeIf(writer -> !fields.contains(writer.getName()));
        return beanProperties;
    }

}

