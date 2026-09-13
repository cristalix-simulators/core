package dev.matswuuu.simulator.awakening;

import dev.matswuuu.simulator.stat.Stat;

import java.util.Collection;

public interface Awakened {

    default void applyStatsBonus(Collection<Stat> stats) {
        double basePercent = getBaseStatUpgradePercent();
        int awakeningTimes = getAwakeningTimes();
        double multiplier = 1 + basePercent;

        for (Stat stat : stats) {
            double value = stat.getValue();
            for (int i = 0; i < awakeningTimes; i++) {
                value *= multiplier;
            }
            stat.setValue(value);
        }
    }

    int getAwakeningTimes();

    void setAwakeningTimes(int awakeningTimes);

    double getBaseStatUpgradePercent();

}
