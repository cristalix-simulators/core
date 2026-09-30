package dev.matswuuu.simulator.stat;

import dev.matswuuu.simulator.number.BigNumber;

import java.util.*;

public class TestStatHolder implements StatHolder {

    private final Map<String, Stat> stats = new HashMap<>();
    private final Set<StatProvider> statProviders = new HashSet<>();
    private StatNormalizer statNormalizer = (stat, value) -> value;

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

    @Override
    public void setStatNormalizer(StatNormalizer statNormalizer) {
        this.statNormalizer = statNormalizer;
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
        Stat baseStat = stats.get(statName);
        if (baseStat == null) {
            throw new IllegalStateException("Stat " + statName + " is not registered");
        }

        Stat stat = baseStat.copy();
        for (StatProvider statProvider : statProviders) {
            mergeStats(stat, statProvider.getStats());
        }

        return statNormalizer.getNormalizedValue(baseStat, new BigNumber(stat.getValue()));
    }
}
