package dev.matswuuu.simulator.stat.config;

import dev.matswuuu.simulator.stat.PercentStat;
import dev.matswuuu.simulator.stat.Stat;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class PercentStatDefinition extends StatDefinition {

    private double defaultValue;
    private double minValue = Double.MIN_VALUE;
    private double maxValue = Double.MAX_VALUE;

    @Override
    public Stat createStat() {
        PercentStat stat = new PercentStat();
        stat.setName(getName());
        stat.setDisplayName(getDisplayName());
        stat.setTextureDisplay(getTextureDisplay());
        stat.setValue(getDefaultValue());
        stat.setMinValue(getMinValue());
        stat.setMaxValue(getMaxValue());
        return stat;
    }

}
