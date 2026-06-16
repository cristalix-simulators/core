package dev.matswuuu.simulator.stat.persistent;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.matswuuu.simulator.TypeRegistry;
import dev.matswuuu.simulator.stat.FlatStat;
import dev.matswuuu.simulator.stat.PercentStat;
import dev.matswuuu.simulator.stat.Stat;
import lombok.Data;
import lombok.SneakyThrows;

import java.lang.reflect.Field;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "type"
)
@Data
public abstract class StatDocument<T extends Stat> {

    @SuppressWarnings({"rawtypes"})
    public static final TypeRegistry<StatDocument> REGISTRY = new TypeRegistry<>(StatDocument.class, map -> {
        map.put(FlatStat.TYPE, FlatStatDocument.class);
        map.put(PercentStat.TYPE, PercentStatDocument.class);
    });

    private String name;

    protected StatDocument() {

    }

    protected abstract void write(T stat);

    protected abstract T read();

    @SneakyThrows
    @SuppressWarnings("unchecked")
    public static <T extends Stat> StatDocument<T> from(T stat) {
        String type = Stat.REGISTRY.getSubtype(stat.getClass());
        Class<StatDocument<T>> subclass = (Class<StatDocument<T>>) REGISTRY.getSubclass(type);
        StatDocument<T> document = subclass.getConstructor().newInstance();
        document.write(stat);
        return document;
    }

    @SneakyThrows
    public static Stat to(StatDocument<?> document) {
        return document.read();
    }

}
