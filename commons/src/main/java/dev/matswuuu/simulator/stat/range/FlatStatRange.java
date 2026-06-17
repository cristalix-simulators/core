package dev.matswuuu.simulator.stat.range;

import dev.matswuuu.simulator.random.DoubleRange;
import dev.matswuuu.simulator.stat.FlatStat;
import dev.matswuuu.simulator.stat.Stat;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class FlatStatRange extends StatRange<FlatStat> {

    private DoubleRange value;

    @Override
    public boolean supports(Stat stat) {
        return stat.getClass() == FlatStat.class && super.supports(stat);
    }

    @Override
    public FlatStat random() {
        FlatStat stat = new FlatStat();
        stat.setName(getName());
        stat.setValue(getValue().random());
        return stat;
    }

    @Override
    public void normalize(FlatStat stat) {
        stat.setValue(value.normalize(stat.getValue()));
    }

    @Override
    public String getDisplayValue() {
        DoubleRange value = getValue();
        String min = FlatStat.getDisplayValue(value.getMin());
        String max = FlatStat.getDisplayValue(value.getMax());
        return String.format("§от %s до %s", min, max);
    }

}
