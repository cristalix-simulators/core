package dev.matswuuu.simulator.stat.range;

import dev.matswuuu.simulator.stat.Stat;
import lombok.Data;

@Data
public abstract class StatRange<T extends Stat> {

    protected String name;

    public StatRange() {

    }

    public abstract T random();

    public abstract void normalize(T stat);

    public boolean supports(Stat stat) {
        return stat.getName().equals(name);
    }

}
