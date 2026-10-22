package dev.matswuuu.simulator.stat.range;

import dev.matswuuu.simulator.TypeRegistry;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.random.DoubleRange;
import dev.matswuuu.simulator.stat.FlatStat;
import dev.matswuuu.simulator.stat.PercentStat;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.visual.display.text.TextDisplay;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import lombok.Data;

@Data
public abstract class StatRange<T extends Stat> {

    @SuppressWarnings("rawtypes")
    public static final TypeRegistry<StatRange> REGISTRY = new TypeRegistry<>(StatRange.class, map -> {
        map.put(FlatStat.TYPE, FlatStatRange.class);
        map.put(PercentStat.TYPE, PercentStatRange.class);
    });

    protected String name;
    protected String displayName;
    protected DoubleRange value;
    protected TextDisplay textDisplay;
    private double softCap;
    private double hardCap;

    public StatRange() {

    }

    public abstract T random();

    public abstract T random(double qualityFraction);

    public abstract void normalize(T stat);

    public abstract String getDisplayValue();

    public boolean supports(Stat stat) {
        return stat.getName().equals(name);
    }

    public String getWithName() {
        return SimulatorI18n.of(SimulatorI18n.STAT_WITH_NAME, displayName, getDisplayValue());
    }

    protected double rollValue(double qualityFraction) {
        DoubleRange value = getValue();
        return value.getMin() + (value.getMax() - value.getMin()) * qualityFraction;
    }

}
