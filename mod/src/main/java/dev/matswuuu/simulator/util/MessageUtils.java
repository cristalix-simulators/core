package dev.matswuuu.simulator.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonObject;
import dev.matswuuu.message.JsonUtils;
import dev.matswuuu.simulator.TypeRegistry;
import gg.cristalix.enginex.Enginex;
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
        registerDeserializer(registry.getRootClass(), registry);
    }

    public <T> void registerDeserializer(Class<?> clazz, TypeRegistry<T> registry) {
        JsonUtils.customize(builder -> registerDeserializer(builder, clazz, registry));
    }

    public <T> void registerDeserializer(GsonBuilder builder,
                                         Class<?> clazz,
                                         TypeRegistry<T> registry) {
        Gson delegate = builder.create();
        builder.registerTypeAdapter(clazz, (JsonDeserializer<T>) (json, typeOfT, context) -> {
            JsonObject object = json.getAsJsonObject();
            String typeField = registry.getTypeField();
            if (!object.has(typeField)) {
                throw new IllegalStateException("No field " + typeField + " in " + object);
            }

            String type = object.get(typeField).getAsString();
            Class<? extends T> subclass = registry.getSubclass(type);
            if (subclass == null) {
                throw new IllegalArgumentException("Unknown type: " + type);
            }

            if (subclass == clazz) {
                return delegate.fromJson(json, subclass);
            }

            return context.deserialize(json, subclass);
        });
    }

}
