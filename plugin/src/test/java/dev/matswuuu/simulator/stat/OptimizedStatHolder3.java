package dev.matswuuu.simulator.stat;

import dev.matswuuu.simulator.number.BigNumber;

import java.util.*;

public class OptimizedStatHolder3 implements StatHolder {

    private final Map<String, Stat> stats = new HashMap<>();
    private final List<StatProvider> statProviders = new ArrayList<>();
    private final Map<String, CacheEntry> statValueCache = new HashMap<>();
    private StatNormalizer statNormalizer = (stat, value) -> value;

    private static class CacheEntry {
        final BigNumber value;
        final int[] providerRefs;

        CacheEntry(BigNumber value, int[] providerRefs) {
            this.value = value;
            this.providerRefs = providerRefs;
        }
    }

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

    @Override
    public BigNumber getStatValue(String statName) {
        CacheEntry entry = statValueCache.get(statName);
        if (entry != null && refsMatch(entry.providerRefs)) {
            return entry.value;
        }

        Stat baseStat = stats.get(statName);
        if (baseStat == null) {
            throw new IllegalStateException("Stat " + statName + " is not registered");
        }

        double result = baseStat.getValue();
        int[] refs = new int[statProviders.size()];
        for (int i = 0; i < statProviders.size(); i++) {
            Collection<Stat> providerStats = statProviders.get(i).getStats();
            refs[i] = System.identityHashCode(providerStats);
            for (Stat providerStat : providerStats) {
                if (providerStat.getName().equals(statName)
                        && providerStat.getClass() == baseStat.getClass()) {
                    result += providerStat.getValue();
                }
            }
        }

        BigNumber value = statNormalizer.getNormalizedValue(baseStat, new BigNumber(result));
        statValueCache.put(statName, new CacheEntry(value, refs));
        return value;
    }

    private boolean refsMatch(int[] cachedRefs) {
        if (cachedRefs.length != statProviders.size()) return false;
        for (int i = 0; i < statProviders.size(); i++) {
            Collection<Stat> current = statProviders.get(i).getStats();
            if (System.identityHashCode(current) != cachedRefs[i]) return false;
        }
        return true;
    }
}
