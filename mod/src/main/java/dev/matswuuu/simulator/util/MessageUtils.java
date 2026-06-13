package dev.matswuuu.simulator.util;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonObject;
import dev.matswuuu.message.JsonUtils;
import dev.matswuuu.simulator.TypeRegistry;
import gg.cristalix.enginex.math.V3;
import lombok.experimental.UtilityClass;

@UtilityClass
public class MessageUtils {

    public V3 from(double[] v3) {
        return new V3(v3[0], v3[1], v3[2]);
    }

    public <T> void registerDeserializer(TypeRegistry<T> registry) {
        JsonUtils.customize(builder -> registerDeserializer(builder, registry));
    }

    public <T> void registerDeserializer(GsonBuilder builder, TypeRegistry<T> registry) {
        builder.registerTypeAdapter(registry.getRootClass(), (JsonDeserializer<T>) (json, typeOfT, context) -> {
            JsonObject object = json.getAsJsonObject();
            String type = object.get(registry.getTypeField()).getAsString();
            Class<? extends T> clazz = registry.getSubclass(type);
            if (clazz == null) {
                throw new IllegalArgumentException("Unknown type: " + type);
            }
            return context.deserialize(json, clazz);
        });
    }

}
