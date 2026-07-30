package dev.matswuuu.simulator.stat;

import dev.matswuuu.simulator.number.BigNumber;
import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;

import java.util.*;
import java.util.concurrent.TimeUnit;

@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.SECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(1)
@State(Scope.Benchmark)
public class StatValueBenchmark {

    private static final String[] STAT_NAMES = {
            "damage", "defense", "speed", "critChance", "critDamage",
            "hp", "mana", "regen", "armor", "穿透"
    };

    private TestStatHolder naiveNoProviders;
    private TestStatHolder naiveTwoProvidersOneStat;
    private TestStatHolder naiveTwoProvidersFiveStats;
    private TestStatHolder naiveTenProvidersFiveStats;

    private OptimizedStatHolder optimizedNoProviders;
    private OptimizedStatHolder optimizedTwoProvidersOneStat;
    private OptimizedStatHolder optimizedTwoProvidersFiveStats;
    private OptimizedStatHolder optimizedTenProvidersFiveStats;

    private OptimizedStatHolder optimized2_invalidate1of10;
    private OptimizedStatHolder2 optimized2g_invalidate1of10;
    private OptimizedStatHolder3 optimized3_steadyState;
    private OptimizedStatHolder3 optimized3_refChange;

    private OptimizedStatHolder4 optimized4_steadyState;
    private OptimizedStatHolder4 optimized4_refChange;

    private List<Stat> providerStats;
    private List<Stat> providerStatsAlt;
    private boolean toggle;
    private List<Stat> refProvider0;
    private List<Stat> refProvider0Alt;

    private static FlatStat flatStat(String name, double value) {
        FlatStat stat = new FlatStat();
        stat.setName(name);
        stat.setDisplayName(name);
        stat.setValue(value);
        stat.setMinValue(-Double.MAX_VALUE);
        stat.setMaxValue(Double.MAX_VALUE);
        return stat;
    }

    @Setup(Level.Trial)
    public void setup() {
        // --- Naive ---
        naiveNoProviders = new TestStatHolder();
        naiveNoProviders.registerStat(flatStat("damage", 100.0));

        naiveTwoProvidersOneStat = new TestStatHolder();
        naiveTwoProvidersOneStat.registerStat(flatStat("damage", 100.0));
        naiveTwoProvidersOneStat.registerStatProvider(() -> Collections.singletonList(flatStat("damage", 10.0)));
        naiveTwoProvidersOneStat.registerStatProvider(() -> Collections.singletonList(flatStat("damage", 20.0)));

        naiveTwoProvidersFiveStats = new TestStatHolder();
        naiveTwoProvidersFiveStats.registerStat(flatStat("damage", 100.0));
        naiveTwoProvidersFiveStats.registerStatProvider(() -> {
            List<Stat> stats = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                stats.add(flatStat("stat_" + i, i * 10.0));
            }
            return stats;
        });
        naiveTwoProvidersFiveStats.registerStatProvider(() -> {
            List<Stat> stats = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                stats.add(flatStat("stat_" + (i + 5), (i + 5) * 10.0));
            }
            return stats;
        });

        naiveTenProvidersFiveStats = new TestStatHolder();
        naiveTenProvidersFiveStats.registerStat(flatStat("damage", 100.0));
        for (int p = 0; p < 10; p++) {
            final int offset = p * 5;
            naiveTenProvidersFiveStats.registerStatProvider(() -> {
                List<Stat> stats = new ArrayList<>();
                for (int i = 0; i < 5; i++) {
                    stats.add(flatStat("stat_" + (offset + i), (offset + i) * 10.0));
                }
                return stats;
            });
        }

        // --- Optimized ---
        optimizedNoProviders = new OptimizedStatHolder();
        optimizedNoProviders.registerStat(flatStat("damage", 100.0));

        optimizedTwoProvidersOneStat = new OptimizedStatHolder();
        optimizedTwoProvidersOneStat.registerStat(flatStat("damage", 100.0));
        optimizedTwoProvidersOneStat.registerStatProvider(() -> Collections.singletonList(flatStat("damage", 10.0)));
        optimizedTwoProvidersOneStat.registerStatProvider(() -> Collections.singletonList(flatStat("damage", 20.0)));

        optimizedTwoProvidersFiveStats = new OptimizedStatHolder();
        optimizedTwoProvidersFiveStats.registerStat(flatStat("damage", 100.0));
        optimizedTwoProvidersFiveStats.registerStatProvider(() -> {
            List<Stat> stats = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                stats.add(flatStat("stat_" + i, i * 10.0));
            }
            return stats;
        });
        optimizedTwoProvidersFiveStats.registerStatProvider(() -> {
            List<Stat> stats = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                stats.add(flatStat("stat_" + (i + 5), (i + 5) * 10.0));
            }
            return stats;
        });

        optimizedTenProvidersFiveStats = new OptimizedStatHolder();
        optimizedTenProvidersFiveStats.registerStat(flatStat("damage", 100.0));
        for (int p = 0; p < 10; p++) {
            final int offset = p * 5;
            optimizedTenProvidersFiveStats.registerStatProvider(() -> {
                List<Stat> stats = new ArrayList<>();
                for (int i = 0; i < 5; i++) {
                    stats.add(flatStat("stat_" + (offset + i), (offset + i) * 10.0));
                }
                return stats;
            });
        }

        // --- Invalidation comparison: 10 registered stats, 2 providers, 1 stat each ---
        providerStats = Arrays.asList(flatStat("damage", 10.0), flatStat("defense", 20.0));

        optimized2_invalidate1of10 = new OptimizedStatHolder();
        for (String name : STAT_NAMES) {
            optimized2_invalidate1of10.registerStat(flatStat(name, 100.0));
        }
        optimized2_invalidate1of10.registerStatProvider(() -> providerStats);

        optimized2g_invalidate1of10 = new OptimizedStatHolder2();
        for (String name : STAT_NAMES) {
            optimized2g_invalidate1of10.registerStat(flatStat(name, 100.0));
        }
        optimized2g_invalidate1of10.registerStatProvider(() -> providerStats);

        // --- OptimizedStatHolder3: reference-tracking ---
        optimized3_steadyState = new OptimizedStatHolder3();
        for (String name : STAT_NAMES) {
            optimized3_steadyState.registerStat(flatStat(name, 100.0));
        }
        optimized3_steadyState.registerStatProvider(() -> providerStats);

        providerStatsAlt = new ArrayList<>(providerStats);
        optimized3_refChange = new OptimizedStatHolder3();
        for (String name : STAT_NAMES) {
            optimized3_refChange.registerStat(flatStat(name, 100.0));
        }
        optimized3_refChange.registerStatProvider(() -> toggle ? providerStats : providerStatsAlt);

        // --- OptimizedStatHolder4: per-stat provider indexing ---
        optimized4_steadyState = new OptimizedStatHolder4();
        for (String name : STAT_NAMES) {
            optimized4_steadyState.registerStat(flatStat(name, 100.0));
        }
        optimized4_steadyState.registerStatProvider(() -> providerStats);

        refProvider0 = new ArrayList<>();
        refProvider0Alt = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            refProvider0.add(flatStat(STAT_NAMES[i], 10.0));
            refProvider0Alt.add(flatStat(STAT_NAMES[i], 20.0));
        }
        optimized4_refChange = new OptimizedStatHolder4();
        for (String name : STAT_NAMES) {
            optimized4_refChange.registerStat(flatStat(name, 100.0));
        }
        optimized4_refChange.registerStatProvider(() -> toggle ? refProvider0 : refProvider0Alt);
        optimized4_refChange.registerStatProvider(() -> providerStats);
    }

    private void warmCache(OptimizedStatHolder holder) {
        for (String name : STAT_NAMES) {
            holder.getStatValue(name);
        }
    }

    private void warmCache2(OptimizedStatHolder2 holder) {
        for (String name : STAT_NAMES) {
            holder.getStatValue(name);
        }
    }

    private void warmCache3(OptimizedStatHolder3 holder) {
        for (String name : STAT_NAMES) {
            holder.getStatValue(name);
        }
    }

    private void warmCache4(OptimizedStatHolder4 holder) {
        for (String name : STAT_NAMES) {
            holder.getStatValue(name);
        }
    }

    // --- Naive benchmarks ---

    @Benchmark
    public void naive_noProviders(Blackhole bh) {
        bh.consume(naiveNoProviders.getStatValue("damage"));
    }

    @Benchmark
    public void naive_twoProviders_1StatEach(Blackhole bh) {
        bh.consume(naiveTwoProvidersOneStat.getStatValue("damage"));
    }

    @Benchmark
    public void naive_twoProviders_5StatsEach(Blackhole bh) {
        bh.consume(naiveTwoProvidersFiveStats.getStatValue("damage"));
    }

    @Benchmark
    public void naive_tenProviders_5StatsEach(Blackhole bh) {
        bh.consume(naiveTenProvidersFiveStats.getStatValue("damage"));
    }

    // --- Optimized benchmarks ---

    @Benchmark
    public void optimized_noProviders(Blackhole bh) {
        bh.consume(optimizedNoProviders.getStatValue("damage"));
    }

    @Benchmark
    public void optimized_twoProviders_1StatEach(Blackhole bh) {
        bh.consume(optimizedTwoProvidersOneStat.getStatValue("damage"));
    }

    @Benchmark
    public void optimized_twoProviders_5StatsEach(Blackhole bh) {
        bh.consume(optimizedTwoProvidersFiveStats.getStatValue("damage"));
    }

    @Benchmark
    public void optimized_tenProviders_5StatsEach(Blackhole bh) {
        bh.consume(optimizedTenProvidersFiveStats.getStatValue("damage"));
    }

    // --- Invalidation benchmarks: invalidate 1 of 10 stats, then read all 10 ---

    @Benchmark
    public void optimized_invalidate1of10_readAll(Blackhole bh) {
        warmCache(optimized2_invalidate1of10);
        optimized2_invalidate1of10.invalidateCache();
        for (String name : STAT_NAMES) {
            bh.consume(optimized2_invalidate1of10.getStatValue(name));
        }
    }

    @Benchmark
    public void optimized2_selectiveInvalidate1of10_readAll(Blackhole bh) {
        warmCache2(optimized2g_invalidate1of10);
        optimized2g_invalidate1of10.invalidateCache(Collections.singletonList(providerStats.get(0)));
        for (String name : STAT_NAMES) {
            bh.consume(optimized2g_invalidate1of10.getStatValue(name));
        }
    }

    // --- OptimizedStatHolder3 benchmarks ---

    @Benchmark
    public void optimized3_steadyState_readAll(Blackhole bh) {
        warmCache3(optimized3_steadyState);
        for (String name : STAT_NAMES) {
            bh.consume(optimized3_steadyState.getStatValue(name));
        }
    }

    @Benchmark
    public void optimized3_refChange1of10_readAll(Blackhole bh) {
        toggle = !toggle;
        warmCache3(optimized3_refChange);
        for (String name : STAT_NAMES) {
            bh.consume(optimized3_refChange.getStatValue(name));
        }
    }

    // --- OptimizedStatHolder4 benchmarks ---

    @Benchmark
    public void optimized4_steadyState_readAll(Blackhole bh) {
        warmCache4(optimized4_steadyState);
        for (String name : STAT_NAMES) {
            bh.consume(optimized4_steadyState.getStatValue(name));
        }
    }

    @Benchmark
    public void optimized4_providerRefChange_5of10ReadAll(Blackhole bh) {
        toggle = !toggle;
        warmCache4(optimized4_refChange);
        for (String name : STAT_NAMES) {
            bh.consume(optimized4_refChange.getStatValue(name));
        }
    }
}
