package dev.matswuuu.simulator.upgrade.config;

import dev.matswuuu.simulator.stat.Stat;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class StatUpgrade extends Upgrade {

    @NotNull
    private Stat stat;

    @Override
    public boolean isAncestorTo(Upgrade upgrade) {
        if (!(upgrade instanceof StatUpgrade statUpgrade)) return false;
        if (statUpgrade.getStat().getClass() != stat.getClass()) return false;
        return statUpgrade.getStat().getName().equals(stat.getName());
    }

}
