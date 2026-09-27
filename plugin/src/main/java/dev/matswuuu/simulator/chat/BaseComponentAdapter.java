package dev.matswuuu.simulator.chat;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.chat.ComponentSerializer;
import ru.cristalix.core.GlobalSerializers;

import java.lang.reflect.Type;

public final class BaseComponentAdapter implements JsonSerializer<BaseComponent>, JsonDeserializer<BaseComponent> {

    @Override
    public JsonElement serialize(BaseComponent src, Type typeOfSrc, JsonSerializationContext context) {
        return context.serialize(ComponentSerializer.toString(src));
    }

    @Override
    public BaseComponent deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
        if (json.isJsonObject()) {
            return required(json.toString());
        }
        return ChatComponents.parseSingle(json.getAsString());
    }

    public static final class ArrayAdapter implements JsonSerializer<BaseComponent[]>, JsonDeserializer<BaseComponent[]> {

        @Override
        public JsonElement serialize(BaseComponent[] src, Type typeOfSrc, JsonSerializationContext context) {
            return context.serialize(ComponentSerializer.toString(src));
        }

        @Override
        public BaseComponent[] deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
            if (json.isJsonArray()) {
                JsonArray array = json.getAsJsonArray();
                BaseComponent[] result = new BaseComponent[array.size()];
                for (int i = 0; i < array.size(); i++) {
                    result[i] = element(array.get(i));
                }
                return result;
            }
            if (!json.isJsonPrimitive()) {
                throw new JsonParseException("Expected a component string or an array of components");
            }
            return ChatComponents.parse(json.getAsString());
        }

        private BaseComponent element(JsonElement element) {
            if (element.isJsonNull()) {
                throw new JsonParseException("Null component in array");
            }
            return element.isJsonObject()
                    ? required(element.toString())
                    : ChatComponents.parseSingle(element.getAsString());
        }
    }

    private static BaseComponent required(String json) {
        try {
            return ChatComponents.parseRequired(json);
        } catch (IllegalArgumentException e) {
            throw new JsonParseException(e.getMessage(), e);
        }
    }
}
