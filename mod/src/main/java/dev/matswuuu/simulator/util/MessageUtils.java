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
        if (v3.length == 0) {
            return new V3();
        } else if (v3.length == 2) {
            return new V3(v3[0], v3[1]);
        } else if (v3.length == 3) {
            return new V3(v3[0], v3[1], v3[2]);
        } else {
            throw new IllegalArgumentException("Invalid vector length");
        }
    }

    public <T> void registerDeserializer(TypeRegistry<T> registry) {
        JsonUtils.customize(builder -> registerDeserializer(builder, registry));
    }

    public <T> void registerDeserializer(GsonBuilder builder, TypeRegistry<T> registry) {
        builder.registerTypeAdapter(registry.getRootClass(), (JsonDeserializer<T>) (json, typeOfT, context) -> {
            JsonObject object = json.getAsJsonObject();
            String typeField = registry.getTypeField();
            if (!object.has(typeField)) {
                throw new IllegalStateException("No field " + typeField + " in " + object);
            }

            String type = object.get(typeField).getAsString();
            Class<? extends T> clazz = registry.getSubclass(type);
            if (clazz == null) {
                throw new IllegalArgumentException("Unknown type: " + type);
            }
            return context.deserialize(json, clazz);
        });
    }

}
