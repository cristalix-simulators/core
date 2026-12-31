package dev.matswuuu.simulator.awakening;

import dev.matswuuu.simulator.stat.Stat;

import java.util.Collection;

public interface Awakened {

    default void applyStatsBonus(Collection<Stat> stats) {
        int awakeningTimes = getAwakeningTimes();
        double multiplier = 1 + awakeningTimes * getBaseStatUpgradePercent();

        for (Stat stat : stats) {
            stat.setValue(stat.getValue() * multiplier);
        }
    }

    int getAwakeningTimes();

    void setAwakeningTimes(int awakeningTimes);

    double getBaseStatUpgradePercent();

}
