package dev.matswuuu.simulator.stat;

import dev.matswuuu.simulator.TypeRegistry;
import lombok.Data;

@Data
public abstract class Stat implements Comparable<Stat> {

    public static final TypeRegistry<Stat> REGISTRY = new TypeRegistry<>(Stat.class, map -> {
        map.put(FlatStat.TYPE, FlatStat.class);
        map.put(PercentStat.TYPE, PercentStat.class);
    });

    private String name;
    private String displayName;

    public abstract String getDisplayValue();

    public String getWithName() {
        // TODO: i18n
        return displayName + " " + getDisplayValue();
    }

}
