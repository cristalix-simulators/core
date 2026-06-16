package dev.matswuuu.simulator.stat.persistent;

import dev.matswuuu.simulator.stat.FlatStat;
import dev.matswuuu.simulator.stat.Stat;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class FlatStatDocument extends StatDocument<FlatStat> {

    private double value;

    public FlatStatDocument() {

    }

    @Override
    public void write(FlatStat stat) {
        setName(stat.getName());
        setValue(stat.getValue());
    }

    @Override
    public FlatStat read() {
        FlatStat stat = new FlatStat();
        stat.setName(getName());
        stat.setValue(getValue());
        return stat;
    }

}
