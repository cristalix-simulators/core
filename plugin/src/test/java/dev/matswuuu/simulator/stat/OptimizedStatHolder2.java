package dev.matswuuu.simulator.stat;

import dev.matswuuu.simulator.number.BigNumber;

import java.util.*;

public class OptimizedStatHolder2 implements StatHolder {

    private final Map<String, Stat> stats = new HashMap<>();
    private final Set<StatProvider> statProviders = new HashSet<>();
    private final Map<String, BigNumber> statValueCache = new HashMap<>();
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

    public void invalidateCache(Collection<Stat> changedStats) {
        for (Stat stat : changedStats) {
            statValueCache.remove(stat.getName());
        }
    }

    @Override
    public BigNumber getStatValue(String statName) {
        BigNumber cached = statValueCache.get(statName);
        if (cached != null) return cached;

        Stat baseStat = stats.get(statName);
        if (baseStat == null) {
            throw new IllegalStateException("Stat " + statName + " is not registered");
        }

        double result = baseStat.getValue();
        for (StatProvider statProvider : statProviders) {
            for (Stat providerStat : statProvider.getStats()) {
                if (providerStat.getName().equals(statName)
                        && providerStat.getClass() == baseStat.getClass()) {
                    result += providerStat.getValue();
                }
            }
        }

        BigNumber value = statNormalizer.getNormalizedValue(baseStat, new BigNumber(result));
        statValueCache.put(statName, value);
        return value;
    }
}
