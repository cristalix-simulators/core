package dev.matswuuu.simulator.stat;

import dev.matswuuu.simulator.number.BigNumber;

import java.util.*;

public class TestStatHolder implements StatHolder {

    private final Map<String, Stat> stats = new HashMap<>();
    private final Set<StatProvider> statProviders = new HashSet<>();

    @Override
    public void registerStat(Stat stat) {
        String statName = stat.getName();
        if (stats.containsKey(statName)) {
            throw new IllegalStateException("Stat " + statName + " is already registered");
        }
        stats.put(statName, stat);
    }

    @Override
    public void registerStatProvider(StatProvider statProvider) {
        statProviders.add(statProvider);
    }

    private void mergeStats(Stat stat, Iterable<Stat> providerStats) {
        for (Stat providerStat : providerStats) {
            if (stat.canMerge(providerStat)) {
                stat.merge(providerStat);
            }
        }
    }

    @Override
    public BigNumber getStatValue(String statName) {
        Stat stat = stats.get(statName);
        if (stat == null) {
            throw new IllegalStateException("Stat " + statName + " is not registered");
        }

        stat = stat.copy();
        for (StatProvider statProvider : statProviders) {
            mergeStats(stat, statProvider.getStats());
        }

        return new BigNumber(stat.getValue());
    }
}
