package dev.matswuuu.simulator.stat.range;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.random.DoubleRange;
import dev.matswuuu.simulator.stat.FlatStat;
import dev.matswuuu.simulator.stat.Stat;

public class FlatStatRange extends StatRange<FlatStat> {

    @Override
    public boolean supports(Stat stat) {
        return stat.getClass() == FlatStat.class && super.supports(stat);
    }

    @Override
    public FlatStat random() {
        FlatStat stat = new FlatStat();
        stat.setName(getName());
        stat.setDisplayName(getDisplayName());
        stat.setTextDisplay(getTextDisplay());
        stat.setValue(getValue().random());
        return stat;
    }

    @Override
    public FlatStat random(double qualityFraction) {
        FlatStat stat = new FlatStat();
        stat.setName(getName());
        stat.setDisplayName(getDisplayName());
        stat.setTextDisplay(getTextDisplay());
        stat.setValue(rollValue(qualityFraction));
        return stat;
    }

    @Override
    public void normalize(FlatStat stat) {
        stat.setValue(value.normalize(stat.getValue()));
    }

    @Override
    public String getDisplayValue() {
        DoubleRange value = getValue();
        String minColor = Stat.getColor(value.getMin());
        String min = FlatStat.getDisplayValue(value.getMin());
        String maxColor = Stat.getColor(value.getMax());
        String max = FlatStat.getDisplayValue(value.getMax());
        return SimulatorI18n.of(SimulatorI18n.STAT_RANGE, minColor, min, maxColor, max);
    }

}
