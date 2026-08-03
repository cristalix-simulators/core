package dev.matswuuu.simulator.stat;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.util.NumberUtils;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NonNull;

@EqualsAndHashCode(callSuper = true)
@Data
public class PercentStat extends Stat {

    public static final String TYPE = "percent";

    private double value; // Процент /100
    private double minValue;
    private double maxValue;

    public static String getDisplayValue(double value) {
        String prefix = value < 0 ? "" : "+";
        return prefix + (NumberUtils.prettyFormat(value * 100)) + "%";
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
        if (!(stat instanceof PercentStat)) {
            throw new IllegalStateException("Different stat type");
        }
        if (!stat.getName().equals(getName())) {
            throw new IllegalStateException("Different stat");
        }

        PercentStat percentStat = (PercentStat) stat;
        this.value += percentStat.getValue();
    }

    @Override
    public Stat copy() {
        PercentStat stat = new PercentStat();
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
        if (!(o instanceof PercentStat)) return 0;
        PercentStat stat = (PercentStat) o;
        return Double.compare(getValue(), stat.getValue());
    }

}
