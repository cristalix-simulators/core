package dev.matswuuu.simulator.stat.range;

import dev.matswuuu.simulator.random.DoubleRange;
import dev.matswuuu.simulator.stat.FlatStat;
import dev.matswuuu.simulator.stat.PercentStat;
import dev.matswuuu.simulator.stat.Stat;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class PercentStatRange extends StatRange<PercentStat> {

    private DoubleRange value;

    @Override
    public boolean supports(Stat stat) {
        return stat.getClass() == PercentStat.class && super.supports(stat);
    }

    @Override
    public PercentStat random() {
        PercentStat stat = new PercentStat();
        stat.setName(getName());
        stat.setValue(getValue().random());
        return stat;
    }

    @Override
    public void normalize(PercentStat stat) {
        stat.setValue(value.normalize(stat.getValue()));
    }

    @Override
    public String getDisplayValue() {
        DoubleRange value = getValue();
        String min = PercentStat.getDisplayValue(value.getMin());
        String max = PercentStat.getDisplayValue(value.getMax());
        return String.format("от %s до %s", min, max);
    }

}
