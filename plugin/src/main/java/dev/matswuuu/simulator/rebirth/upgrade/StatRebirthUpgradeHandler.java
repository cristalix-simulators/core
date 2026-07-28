package dev.matswuuu.simulator.rebirth.upgrade;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.config.upgrade.StatRebirthUpgrade;
import org.jetbrains.annotations.Nullable;

public class StatRebirthUpgradeHandler implements RebirthUpgradeHandler<StatRebirthUpgrade, SimulatorPlayer> {

    @Override
    public String getDisplayName(StatRebirthUpgrade upgrade) {
        return upgrade.getStat().getDisplayName();
    }

    @Override
    public String getDisplayValue(@Nullable StatRebirthUpgrade previousUpgrade,
                                  StatRebirthUpgrade upgrade) {
        String previousValue = previousUpgrade == null
                ? "0" : previousUpgrade.getStat().getDisplayValue();
        String nextValue = upgrade.getStat().getDisplayValue();
        return "§a%s §7\uE430 §a%s".formatted(previousValue, nextValue);
    }

}
