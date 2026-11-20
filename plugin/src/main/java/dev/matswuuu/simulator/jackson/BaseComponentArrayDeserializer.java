package dev.matswuuu.simulator.jackson;

import dev.matswuuu.simulator.chat.ChatComponents;
import net.md_5.bungee.api.chat.BaseComponent;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ValueDeserializer;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads a {@code BaseComponent[]} from config, accepting either a component json string or an
 * array of components. Shares its parsing rules with the gson adapter used for network
 * payloads: null components are dropped, a plain string degrades to text, and a malformed
 * json object or a null array element is rejected. Text that is an i18n key, including hover
 * text, is turned into a translatable component.
 */
public class BaseComponentArrayDeserializer extends ValueDeserializer<BaseComponent[]> {

    @Override
    public BaseComponent[] deserialize(JsonParser p, DeserializationContext ctxt) throws JacksonException {
        JsonNode node = p.readValueAsTree();
        if (node.isArray()) {
            List<BaseComponent> components = new ArrayList<>(node.size());
            for (JsonNode element : node) {
                components.add(readComponent(element));
            }
            return ChatComponents.translateI18n(components.toArray(ChatComponents.EMPTY));
        }
        if (node.isString()) {
            return ChatComponents.translateI18n(ChatComponents.parse(node.stringValue()));
        }
        return ctxt.reportInputMismatch(BaseComponent[].class, "Expected a component string or an array of components");
    }

    private BaseComponent readComponent(JsonNode node) {
        if (node.isNull()) {
            throw new IllegalArgumentException("Null component in array");
        }
        if (node.isString()) {
            return ChatComponents.parseSingle(node.stringValue());
        }
        return ChatComponents.parseRequired(node.toString());
    }

}
