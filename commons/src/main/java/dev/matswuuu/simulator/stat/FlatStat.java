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
public class FlatStat extends Stat {

    public static final String TYPE = "flat";

    @SerializedName("value")
    private double value;

    public static String getDisplayValue(double value) {
        return Stat.getPrefix(value) + new BigNumber(Math.floor(value)).getFormatted();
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
        stat.setTextDisplay(getTextDisplay());
        stat.setValue(getValue());
        return stat;
    }

    @Override
    public int compareTo(@NonNull Stat o) {
        if (!(o instanceof FlatStat)) return 0;
        FlatStat stat = (FlatStat) o;
        return Double.compare(getValue(), stat.getValue());
    }

}
