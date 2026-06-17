package dev.matswuuu.simulator.stat.range;

import dev.matswuuu.simulator.TypeRegistry;
import dev.matswuuu.simulator.stat.FlatStat;
import dev.matswuuu.simulator.stat.PercentStat;
import dev.matswuuu.simulator.stat.Stat;
import lombok.Data;

@Data
public abstract class StatRange<T extends Stat> {

    @SuppressWarnings("rawtypes")
    public static final TypeRegistry<StatRange> REGISTRY = new TypeRegistry<>(StatRange.class, map -> {
        map.put(FlatStat.TYPE, FlatStatRange.class);
        map.put(PercentStat.TYPE, PercentStatRange.class);
    });

    protected String name;

    public StatRange() {

    }

    public abstract T random();

    public abstract void normalize(T stat);

    public abstract String getDisplayValue();

    public boolean supports(Stat stat) {
        return stat.getName().equals(name);
    }

}
