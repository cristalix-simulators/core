package dev.matswuuu.simulator.stat;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.TypeRegistry;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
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

    @SerializedName("name")
    private String name;
    @SerializedName("displayName")
    private String displayName;
    @SerializedName("textDisplay")
    private TextDisplay textDisplay;

    public static BigNumber softCap(BigNumber value, BigNumber cap) {
        if (cap.equals(0)) {
            return value;
        }

        BigNumber ratio = value.divide(cap);

        // max(0, value)
        if (ratio.lessThan(0)) {
            return new BigNumber(0);
        }

        // cap * (1 - e^(-value / cap))
        BigNumber exp = ratio.negate().exp();

        return cap.multiply(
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
        return SimulatorI18n.of(SimulatorI18n.STAT_WITH_NAME, getDisplayName(), getColor() + getDisplayValue());
    }

}
