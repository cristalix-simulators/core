package dev.matswuuu.simulator.stat.persistent;

import dev.matswuuu.simulator.stat.PercentStat;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class PercentStatDocument extends StatDocument<PercentStat> {

    private double value;

    public PercentStatDocument() {

    }

    @Override
    public void write(PercentStat stat) {
        setName(stat.getName());
        setValue(stat.getValue());
    }

    @Override
    public PercentStat read() {
        PercentStat stat = new PercentStat();
        stat.setName(getName());
        stat.setValue(getValue());
        return stat;
    }

}
