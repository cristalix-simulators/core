package dev.matswuuu.simulator.stat.config;

import dev.matswuuu.simulator.stat.PercentStat;
import dev.matswuuu.simulator.stat.Stat;
import lombok.Data;
import lombok.EqualsAndHashCode;

public class PercentStatDefinition extends StatDefinition {

    @Override
    public Stat createStat() {
        PercentStat stat = new PercentStat();
        stat.setName(getName());
        stat.setDisplayName(getDisplayName());
        stat.setTextureDisplay(getTextureDisplay());
        stat.setValue(getDefaultValue());
        return stat;
    }

}
