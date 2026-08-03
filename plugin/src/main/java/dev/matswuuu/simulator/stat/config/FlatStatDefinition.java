package dev.matswuuu.simulator.stat.config;

import dev.matswuuu.simulator.stat.FlatStat;
import dev.matswuuu.simulator.stat.Stat;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class FlatStatDefinition extends StatDefinition {

    private double defaultValue;
    private double minValue = Double.MIN_VALUE;
    private double maxValue = Double.MAX_VALUE;

    @Override
    public Stat createStat() {
        FlatStat stat = new FlatStat();
        stat.setName(getName());
        stat.setDisplayName(getDisplayName());
        stat.setTextureDisplay(getTextureDisplay());
        stat.setValue(getDefaultValue());
        stat.setMinValue(getMinValue());
        stat.setMaxValue(getMaxValue());
        return stat;
    }

}
