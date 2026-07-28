package dev.matswuuu.simulator.stat;

import dev.matswuuu.simulator.TypeRegistry;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

@Data
public abstract class Stat implements Comparable<Stat> {

    public static final TypeRegistry<Stat> REGISTRY = new TypeRegistry<>(Stat.class, map -> {
        map.put(FlatStat.TYPE, FlatStat.class);
        map.put(PercentStat.TYPE, PercentStat.class);
    });

    private String name;
    private String displayName;

    public abstract double getValue();

    public abstract String getDisplayValue();

    public abstract void merge(Stat stat);

    public abstract Stat copy();

    public boolean canMerge(Stat other) {
        if (getClass() != other.getClass()) {
            return false;
        }
        return other.getName().equals(getName());
    }

    public String getWithName() {
        // TODO: i18n
        return displayName + " " + getDisplayValue();
    }

}
