package dev.matswuuu.simulator.stat;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.util.NumberUtils;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NonNull;
import lombok.ToString;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class PercentStat extends Stat {

    public static final String TYPE = "percent";

    @SerializedName("value")
    private double value; // Процент /100

    public static String getDisplayValue(double value) {
        return Stat.getPrefix(value * 100) + (new BigNumber(NumberUtils.round(value * 100, 6)).getFormatted()) + "%";
    }

    @Override
    public double getValue() {
        return value;
    }

    @Override
    public void setValue(double value) {
        this.value = value;
    }

    @Override
    public String getDisplayValue() {
        return getDisplayValue(getValue());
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
        stat.setTextDisplay(getTextDisplay());
        stat.setValue(getValue());
        return stat;
    }

    @Override
    public String getColor() {
        return getColor(getValue() * 100);
    }

    @Override
    public String getPrefix() {
        return getPrefix(getValue() * 100);
    }

    @Override
    public int compareTo(@NonNull Stat o) {
        if (!(o instanceof PercentStat)) return 0;
        PercentStat stat = (PercentStat) o;
        return Double.compare(getValue(), stat.getValue());
    }

}
