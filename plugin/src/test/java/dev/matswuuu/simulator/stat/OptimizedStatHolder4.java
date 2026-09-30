package dev.matswuuu.simulator.stat;

import dev.matswuuu.simulator.number.BigNumber;

import java.util.*;

public class OptimizedStatHolder4 implements StatHolder {

    private final Map<String, Stat> stats = new HashMap<>();
    private final List<StatProvider> statProviders = new ArrayList<>();

    private final Map<String, CacheEntry> statValueCache = new HashMap<>();
    private StatNormalizer statNormalizer = (stat, value) -> value;

    private static class CacheEntry {
        final BigNumber value;
        final int providerCount;
        final int[] allProviderHashes;

        CacheEntry(BigNumber value, int providerCount, int[] allProviderHashes) {
            this.value = value;
            this.providerCount = providerCount;
            this.allProviderHashes = allProviderHashes;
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
        statValueCache.clear();
    }

    @Override
    public void setStatNormalizer(StatNormalizer statNormalizer) {
        this.statNormalizer = statNormalizer;
    }

    @Override
    public BigNumber getStatValue(String statName) {
        CacheEntry entry = statValueCache.get(statName);
        if (entry != null && isFresh(entry)) {
            return entry.value;
        }

        Stat baseStat = stats.get(statName);
        if (baseStat == null) {
            throw new IllegalStateException("Stat " + statName + " is not registered");
        }

        double result = baseStat.getValue();
        int[] providerHashes = new int[statProviders.size()];

        for (int i = 0; i < statProviders.size(); i++) {
            Collection<Stat> coll = statProviders.get(i).getStats();
            providerHashes[i] = computeContentHash(i, coll);

            for (Stat providerStat : coll) {
                if (providerStat.getName().equals(statName)
                        && providerStat.getClass() == baseStat.getClass()) {
                    result += providerStat.getValue();
                }
            }
        }

        BigNumber value = statNormalizer.getNormalizedValue(baseStat, new BigNumber(result));
        statValueCache.put(statName, new CacheEntry(value, statProviders.size(), providerHashes));
        return value;
    }

    private boolean isFresh(CacheEntry entry) {
        if (entry.providerCount != statProviders.size()) return false;
        for (int i = 0; i < statProviders.size(); i++) {
            Collection<Stat> coll = statProviders.get(i).getStats();
            int currentHash = computeContentHash(i, coll);
            if (currentHash != entry.allProviderHashes[i]) {
                return false;
            }
        }
        return true;
    }

    private static int computeContentHash(int providerIndex, Collection<Stat> coll) {
        int h = providerIndex;
        h = 31 * h + coll.size();
        for (Stat s : coll) {
            h = 31 * h + s.getName().hashCode();
            h = 31 * h + Double.hashCode(s.getValue());
        }
        return h;
    }
}
