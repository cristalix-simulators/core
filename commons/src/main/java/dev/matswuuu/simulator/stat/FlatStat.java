package dev.matswuuu.simulator.stat;

import dev.matswuuu.simulator.util.NumberUtils;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NonNull;

@EqualsAndHashCode(callSuper = true)
@Data
public class FlatStat extends Stat {

    public static final String TYPE = "flat";

    private double value;
    private double minValue;
    private double maxValue;

    public static String getDisplayValue(double value) {
        String prefix = value < 0 ? "" : "+";
        return prefix + NumberUtils.prettyFormat(value);
    }

    @Override
    public double getValue() {
        return Math.min(maxValue, Math.max(minValue, value));
    }

    @Override
    public String getDisplayValue() {
        return getDisplayValue(value);
    }

    @Override
    public void merge(Stat stat) {
        if (!(stat instanceof FlatStat)) {
            throw new IllegalStateException("Different stat type");
        }
        if (!stat.getName().equals(getName())) {
            throw new IllegalStateException("Different stat");
        }

        FlatStat flatStat = (FlatStat) stat;
        this.value += flatStat.getValue();
    }

    @Override
    public Stat copy() {
        FlatStat stat = new FlatStat();
        stat.setName(getName());
        stat.setDisplayName(getDisplayName());
        stat.setTextureDisplay(getTextureDisplay());
        stat.setValue(getValue());
        stat.setMinValue(getMinValue());
        stat.setMaxValue(getMaxValue());
        return stat;
    }

    @Override
    public int compareTo(@NonNull Stat o) {
        if (!(o instanceof FlatStat)) return 0;
        FlatStat stat = (FlatStat) o;
        return Double.compare(getValue(), stat.getValue());
    }

}
