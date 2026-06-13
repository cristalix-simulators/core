package dev.matswuuu.simulator.jackson;

import dev.matswuuu.simulator.AppModule;
import dev.matswuuu.simulator.core.realm.RealmIdDeserializer;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.stat.StatMixin;
import dev.matswuuu.simulator.stat.StatRangeMixin;
import dev.matswuuu.simulator.stat.range.StatRange;
import ru.cristalix.core.realm.RealmId;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;

import java.util.function.Consumer;

public class ObjectMapperModule implements AppModule {

    private JsonMapper.Builder builder = JsonMapper.builder();

    public ObjectMapperModule() {
        configure(b -> {
            SimpleModule module = new SimpleModule();
            module.addDeserializer(RealmId.class, new RealmIdDeserializer());
            b.addModule(module);

            b.addMixIn(Stat.class, StatMixin.class);
            b.addMixIn(StatRange.class, StatRangeMixin.class);
        });
    }

    public ObjectMapperModule configure(Consumer<JsonMapper.Builder> configurer) {
        if (builder == null) {
            throw new IllegalStateException("json mapper is already initialized");
        }
        configurer.accept(builder);
        return this;
    }

    public JsonMapper buildMapper() {
        JsonMapper jsonMapper = builder.build();
        builder = null;
        return jsonMapper;
    }

}
