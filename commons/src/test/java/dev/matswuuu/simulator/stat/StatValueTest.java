package dev.matswuuu.simulator.stat;

import dev.matswuuu.simulator.number.BigNumber;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class StatValueTest {

    private static FlatStat flatStat(String name, double value) {
        FlatStat stat = new FlatStat();
        stat.setName(name);
        stat.setDisplayName(name);
        stat.setValue(value);
        stat.setMinValue(-Double.MAX_VALUE);
        stat.setMaxValue(Double.MAX_VALUE);
        return stat;
    }

    private static PercentStat percentStat(String name, double value) {
        PercentStat stat = new PercentStat();
        stat.setName(name);
        stat.setDisplayName(name);
        stat.setValue(value);
        stat.setMinValue(-Double.MAX_VALUE);
        stat.setMaxValue(Double.MAX_VALUE);
        return stat;
    }

    @Test
    void noProviders_returnsBaseValue() {
        TestStatHolder holder = new TestStatHolder();
        holder.registerStat(flatStat("damage", 100.0));

        BigNumber result = holder.getStatValue("damage");
        assertEquals(100.0, result.toDouble(), 1e-9);
    }

    @Test
    void oneProviderMatchingFlatStat_mergesCorrectly() {
        TestStatHolder holder = new TestStatHolder();
        holder.registerStat(flatStat("damage", 100.0));
        holder.registerStatProvider(() -> Collections.singletonList(flatStat("damage", 50.0)));

        BigNumber result = holder.getStatValue("damage");
        assertEquals(150.0, result.toDouble(), 1e-9);
    }

    @Test
    void multipleProvidersMerge() {
        TestStatHolder holder = new TestStatHolder();
        holder.registerStat(flatStat("damage", 100.0));
        holder.registerStatProvider(() -> Collections.singletonList(flatStat("damage", 30.0)));
        holder.registerStatProvider(() -> Collections.singletonList(flatStat("damage", 20.0)));

        BigNumber result = holder.getStatValue("damage");
        assertEquals(150.0, result.toDouble(), 1e-9);
    }

    @Test
    void nonMatchingProviderStat_skipped() {
        TestStatHolder holder = new TestStatHolder();
        holder.registerStat(flatStat("damage", 100.0));
        holder.registerStatProvider(() -> {
            List<Stat> stats = new ArrayList<>();
            stats.add(flatStat("defense", 999.0));
            stats.add(flatStat("damage", 10.0));
            return stats;
        });

        BigNumber result = holder.getStatValue("damage");
        assertEquals(110.0, result.toDouble(), 1e-9);
    }

    @Test
    void percentStat_mergesCorrectly() {
        TestStatHolder holder = new TestStatHolder();
        holder.registerStat(percentStat("speed", 0.1));
        holder.registerStatProvider(() -> Collections.singletonList(percentStat("speed", 0.2)));

        BigNumber result = holder.getStatValue("speed");
        assertEquals(0.3, result.toDouble(), 1e-9);
    }

    @Test
    void unregisteredStat_throws() {
        TestStatHolder holder = new TestStatHolder();
        assertThrows(IllegalStateException.class, () -> holder.getStatValue("nonexistent"));
    }

    @Test
    void calculate_multipliesMultipleStats() {
        TestStatHolder holder = new TestStatHolder();
        holder.registerStat(flatStat("a", 2.0));
        holder.registerStat(flatStat("b", 3.0));
        holder.registerStat(flatStat("c", 4.0));

        BigNumber result = holder.calculate(new BigNumber(10.0), "a", "b", "c");
        assertEquals(240.0, result.toDouble(), 1e-9);
    }

    @Test
    void differentTypeProviderStat_skipped() {
        TestStatHolder holder = new TestStatHolder();
        holder.registerStat(flatStat("damage", 100.0));
        holder.registerStatProvider(() -> Collections.singletonList(percentStat("damage", 0.5)));

        BigNumber result = holder.getStatValue("damage");
        assertEquals(100.0, result.toDouble(), 1e-9);
    }

    @Test
    void emptyProviders_returnsBaseValue() {
        TestStatHolder holder = new TestStatHolder();
        holder.registerStat(flatStat("damage", 42.0));
        holder.registerStatProvider(() -> Collections.emptyList());

        BigNumber result = holder.getStatValue("damage");
        assertEquals(42.0, result.toDouble(), 1e-9);
    }

    @Test
    void optimized2_selectiveInvalidation_onlyRemovesAffectedStats() {
        OptimizedStatHolder2 holder = new OptimizedStatHolder2();
        holder.registerStat(flatStat("damage", 100.0));
        holder.registerStat(flatStat("defense", 200.0));
        holder.registerStat(flatStat("speed", 300.0));
        holder.registerStatProvider(() -> Collections.singletonList(flatStat("damage", 10.0)));

        holder.getStatValue("damage");
        holder.getStatValue("defense");
        holder.getStatValue("speed");

        holder.invalidateCache(Collections.singletonList(flatStat("damage", 0)));

        assertEquals(110.0, holder.getStatValue("damage").toDouble(), 1e-9);
        assertEquals(200.0, holder.getStatValue("defense").toDouble(), 1e-9);
        assertEquals(300.0, holder.getStatValue("speed").toDouble(), 1e-9);
    }

    @Test
    void optimized2_invalidateMultipleStats() {
        OptimizedStatHolder2 holder = new OptimizedStatHolder2();
        holder.registerStat(flatStat("damage", 100.0));
        holder.registerStat(flatStat("defense", 200.0));
        holder.registerStat(flatStat("speed", 300.0));
        holder.registerStatProvider(() -> Collections.singletonList(flatStat("damage", 10.0)));
        holder.registerStatProvider(() -> Collections.singletonList(flatStat("defense", 50.0)));

        holder.getStatValue("damage");
        holder.getStatValue("defense");
        holder.getStatValue("speed");

        List<Stat> changed = new ArrayList<>();
        changed.add(flatStat("damage", 0));
        changed.add(flatStat("defense", 0));
        holder.invalidateCache(changed);

        assertEquals(110.0, holder.getStatValue("damage").toDouble(), 1e-9);
        assertEquals(250.0, holder.getStatValue("defense").toDouble(), 1e-9);
        assertEquals(300.0, holder.getStatValue("speed").toDouble(), 1e-9);
    }

    @Test
    void optimized3_basicGetStatValue() {
        OptimizedStatHolder3 holder = new OptimizedStatHolder3();
        holder.registerStat(flatStat("damage", 100.0));
        holder.registerStatProvider(() -> Collections.singletonList(flatStat("damage", 10.0)));

        assertEquals(110.0, holder.getStatValue("damage").toDouble(), 1e-9);
    }

    @Test
    void optimized4_basicGetStatValue() {
        OptimizedStatHolder4 holder = new OptimizedStatHolder4();
        holder.registerStat(flatStat("damage", 100.0));
        holder.registerStatProvider(() -> Collections.singletonList(flatStat("damage", 10.0)));

        assertEquals(110.0, holder.getStatValue("damage").toDouble(), 1e-9);
    }

    @Test
    void optimized4_providerChange_onlyItsOwnStatsInvalidated() {
        OptimizedStatHolder4 holder = new OptimizedStatHolder4();
        holder.registerStat(flatStat("damage", 100.0));
        holder.registerStat(flatStat("defense", 200.0));
        holder.registerStat(flatStat("speed", 300.0));

        List<Stat> damageStats = new ArrayList<>();
        damageStats.add(flatStat("damage", 10.0));
        List<Stat> defenseStats = new ArrayList<>();
        defenseStats.add(flatStat("defense", 50.0));

        holder.registerStatProvider(() -> damageStats);
        holder.registerStatProvider(() -> defenseStats);

        assertEquals(110.0, holder.getStatValue("damage").toDouble(), 1e-9);
        assertEquals(250.0, holder.getStatValue("defense").toDouble(), 1e-9);
        assertEquals(300.0, holder.getStatValue("speed").toDouble(), 1e-9);

        damageStats.clear();
        damageStats.add(flatStat("damage", 99.0));

        assertEquals(199.0, holder.getStatValue("damage").toDouble(), 1e-9);
        assertEquals(250.0, holder.getStatValue("defense").toDouble(), 1e-9);
        assertEquals(300.0, holder.getStatValue("speed").toDouble(), 1e-9);
    }

    @Test
    void optimized4_newProviderOfferingStat_autoDetected() {
        OptimizedStatHolder4 holder = new OptimizedStatHolder4();
        holder.registerStat(flatStat("damage", 100.0));

        List<Stat> emptyList = new ArrayList<>();
        List<Stat> damageList = new ArrayList<>();
        holder.registerStatProvider(() -> emptyList);

        assertEquals(100.0, holder.getStatValue("damage").toDouble(), 1e-9);

        emptyList.add(flatStat("damage", 50.0));

        assertEquals(150.0, holder.getStatValue("damage").toDouble(), 1e-9);
    }

    @Test
    void optimized4_providerChangesStatOffering_orphanedEntryInvalidated() {
        OptimizedStatHolder4 holder = new OptimizedStatHolder4();
        holder.registerStat(flatStat("damage", 100.0));
        holder.registerStat(flatStat("critChance", 200.0));

        List<Stat> stats = new ArrayList<>();
        stats.add(flatStat("damage", 10.0));
        holder.registerStatProvider(() -> stats);

        assertEquals(110.0, holder.getStatValue("damage").toDouble(), 1e-9);

        stats.clear();
        stats.add(flatStat("critChance", 50.0));

        assertEquals(100.0, holder.getStatValue("damage").toDouble(), 1e-9);
        assertEquals(250.0, holder.getStatValue("critChance").toDouble(), 1e-9);
    }

    @Test
    void optimized4_unrelatedStat_preservedAfterProviderSwap() {
        OptimizedStatHolder4 holder = new OptimizedStatHolder4();
        holder.registerStat(flatStat("damage", 100.0));
        holder.registerStat(flatStat("defense", 200.0));

        List<Stat> damageStats = new ArrayList<>();
        damageStats.add(flatStat("damage", 10.0));
        holder.registerStatProvider(() -> damageStats);

        assertEquals(110.0, holder.getStatValue("damage").toDouble(), 1e-9);
        assertEquals(200.0, holder.getStatValue("defense").toDouble(), 1e-9);

        damageStats.clear();
        damageStats.add(flatStat("damage", 99.0));

        assertEquals(199.0, holder.getStatValue("damage").toDouble(), 1e-9);
        assertEquals(200.0, holder.getStatValue("defense").toDouble(), 1e-9);
    }
}
