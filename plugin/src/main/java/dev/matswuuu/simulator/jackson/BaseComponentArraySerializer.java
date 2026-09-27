package dev.matswuuu.simulator.jackson;

import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.chat.ComponentSerializer;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;

/**
 * Writes a {@code BaseComponent[]} as a component json string, the same shape
 * {@link BaseComponentArrayDeserializer} reads back, so a config value survives a round trip.
 */
public class BaseComponentArraySerializer extends ValueSerializer<BaseComponent[]> {

    @Override
    public void serialize(BaseComponent[] value, JsonGenerator gen, SerializationContext ctxt) throws JacksonException {
        if (value == null || value.length == 0) {
            gen.writeString("");
            return;
        }
        gen.writeString(ComponentSerializer.toString(value));
    }
}
