package dev.matswuuu.simulator.stat.range;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.random.DoubleRange;
import dev.matswuuu.simulator.stat.PercentStat;
import dev.matswuuu.simulator.stat.Stat;

public class PercentStatRange extends StatRange<PercentStat> {

    @Override
    public boolean supports(Stat stat) {
        return stat.getClass() == PercentStat.class && super.supports(stat);
    }

    @Override
    public PercentStat random() {
        PercentStat stat = new PercentStat();
        stat.setName(getName());
        stat.setDisplayName(getDisplayName());
        stat.setTextDisplay(getTextDisplay());
        stat.setValue(getValue().random());
        return stat;
    }

    @Override
    public PercentStat random(double qualityFraction) {
        PercentStat stat = new PercentStat();
        stat.setName(getName());
        stat.setDisplayName(getDisplayName());
        stat.setTextDisplay(getTextDisplay());
        stat.setValue(rollValue(qualityFraction));
        return stat;
    }

    @Override
    public void normalize(PercentStat stat) {
        stat.setValue(value.normalize(stat.getValue()));
    }

    @Override
    public String getDisplayValue() {
        DoubleRange value = getValue();
        String minColor = Stat.getColor(value.getMin() * 100);
        String min = PercentStat.getDisplayValue(value.getMin());
        String maxColor = Stat.getColor(value.getMax() * 100);
        String max = PercentStat.getDisplayValue(value.getMax());
        return SimulatorI18n.of(SimulatorI18n.STAT_RANGE, minColor, min, maxColor, max);
    }

}
