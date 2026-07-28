package dev.matswuuu.simulator.rebirth.config.upgrade;

import dev.matswuuu.simulator.stat.Stat;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class StatRebirthUpgrade extends RebirthUpgrade {

    @NotNull
    private Stat stat;

    @Override
    public boolean isAncestorTo(RebirthUpgrade upgrade) {
        if (!(upgrade instanceof StatRebirthUpgrade statUpgrade)) return false;
        return statUpgrade.getStat().getName().equals(stat.getName());
    }

}
