package dev.matswuuu.simulator.chat;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.chat.ComponentSerializer;
import ru.cristalix.core.GlobalSerializers;

import java.lang.reflect.Type;
import java.util.List;

public final class BaseComponentAdapter implements JsonSerializer<BaseComponent>, JsonDeserializer<BaseComponent> {

    @Override
    public JsonElement serialize(BaseComponent src, Type typeOfSrc, JsonSerializationContext context) {
        return context.serialize(ComponentSerializer.toString(src));
    }

    @Override
    public BaseComponent deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
        if (json.isJsonObject()) {
            return firstOf(ComponentSerializer.parse(json.toString()));
        }
        String raw = json.getAsString();
        try {
            return firstOf(ComponentSerializer.parse(raw));
        } catch (RuntimeException e) {
            return new TextComponent(raw);
        }
    }

    private static BaseComponent firstOf(BaseComponent[] parsed) {
        if (parsed.length == 0) {
            return new TextComponent("");
        }
        BaseComponent first = parsed[0];
        if (parsed.length == 1 && first instanceof TextComponent text
                && "".equals(text.getText())) {
            List<BaseComponent> extra = text.getExtra();
            if (extra != null && extra.size() == 1) {
                return extra.get(0);
            }
        }
        return first;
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
                    result[i] = context.deserialize(array.get(i), BaseComponent.class);
                }
                return result;
            }
            String raw = json.getAsString();
            try {
                BaseComponent[] parsed = ComponentSerializer.parse(raw);
                if (parsed.length == 1 && parsed[0] instanceof TextComponent text
                        && "".equals(text.getText())
                        && (text.getExtra() == null || text.getExtra().isEmpty())) {
                    return new BaseComponent[0];
                }
                return parsed;
            } catch (RuntimeException e) {
                return TextComponent.fromLegacyText(raw);
            }
        }
    }
}
