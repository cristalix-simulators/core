package dev.matswuuu.simulator.stat.config;

import dev.matswuuu.simulator.stat.FlatStat;
import dev.matswuuu.simulator.stat.Stat;
import lombok.Data;
import lombok.EqualsAndHashCode;

public class FlatStatDefinition extends StatDefinition {

    @Override
    public Stat createStat() {
        FlatStat stat = new FlatStat();
        stat.setName(getName());
        stat.setDisplayName(getDisplayName());
        stat.setTextureDisplay(getTextureDisplay());
        stat.setValue(getDefaultValue());
        return stat;
    }

}
