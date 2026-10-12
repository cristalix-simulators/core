package dev.matswuuu.simulator.stat;

import dev.matswuuu.simulator.TypeRegistry;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.display.text.TextDisplay;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import lombok.Data;

@Data
public abstract class Stat implements Comparable<Stat> {

    public static final TypeRegistry<Stat> REGISTRY = new TypeRegistry<>(Stat.class, map -> {
        map.put(FlatStat.TYPE, FlatStat.class);
        map.put(PercentStat.TYPE, PercentStat.class);
    });

    private String name;
    private String displayName;
    private TextDisplay textDisplay;

    public static BigNumber softCap(BigNumber value, BigNumber cap) {
        if (cap.equals(0)) {
            return value.copy();
        }

        BigNumber ratio = value.copy().divide(cap);

        // max(0, value)
        if (ratio.lessThan(0)) {
            return new BigNumber(0);
        }

        // cap * (1 - e^(-value / cap))
        BigNumber exp = ratio.negate().exp();

        return cap.copy().multiply(
                new BigNumber(1).subtract(exp)
        );
    }

    public static String getColor(double value) {
        double rounded = Math.floor(value);
        if (rounded == 0) return "§7";
        return rounded < 0 ? "§c" : "§a";
    }

    public static String getPrefix(double value) {
        double rounded = Math.floor(value);
        if (rounded == 0) return "";
        return rounded < 0 ? "" : "+";
    }

    public abstract double getValue();

    public abstract void setValue(double value);

    public abstract String getDisplayValue();

    public abstract void merge(Stat stat);

    public abstract Stat copy();

    public boolean canMerge(Stat other) {
        if (getClass() != other.getClass()) {
            return false;
        }
        return other.getName().equalsIgnoreCase(getName());
    }

    public String getColor() {
        return getColor(getValue());
    }

    public String getPrefix() {
        return getPrefix(getValue());
    }

    public String getWithName() {
        return displayName + " " + getColor() + getDisplayValue() + "§r";
    }

}
