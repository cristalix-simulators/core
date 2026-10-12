package dev.matswuuu.simulator.stat;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.stat.config.StatConfig;
import dev.matswuuu.simulator.stat.config.StatDefinition;
import dev.matswuuu.simulator.stat.range.StatRange;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import lombok.extern.slf4j.Slf4j;

import java.util.*;

@Slf4j
public class StatService {

    private final Set<EnrichingStatsProvider> enrichingProviders = new HashSet<>();
    private final Set<StatRecalculatedListener<SimulatorPlayer>> statRecalculatedListeners = new HashSet<>();
    private final ConfigSupplier<StatConfig> statConfig;

    public StatService(ConfigSupplier<StatConfig> statConfig) {
        this.statConfig = statConfig;
        init(statConfig.get());
        statConfig.onReload(this::init);
    }

    private void init(StatConfig statConfig) {
        enrichingProviders.forEach(this::enrich);
    }

    public Optional<StatDefinition> getStatDefinition(String statName) {
        return statConfig.get().getStats().stream()
                .filter(definition -> definition.getName().equalsIgnoreCase(statName))
                .findFirst();
    }

    public StatDefinition requireStatDefinition(String statName) {
        return getStatDefinition(statName)
                .orElseThrow(() -> new IllegalStateException("No StatDefinition found for: %s".formatted(statName)));
    }

    public void registerStats(SimulatorPlayer simulatorPlayer) {
        for (StatDefinition statDefinition : statConfig.get().getStats()) {
            Stat stat = statDefinition.createStat();
            simulatorPlayer.registerStat(stat);
        }

        simulatorPlayer.setStatNormalizer(this::getNormalizedValue);
        simulatorPlayer.registerStatProvider(() -> statConfig.get().getDefaultStats());
        statRecalculatedListeners.forEach(simulatorPlayer::registerStatRecalculatedListener);
    }

    private BigNumber getNormalizedValue(Stat stat, BigNumber result) {
        StatDefinition statDefinition = requireStatDefinition(stat.getName());
        result = result.copy();

        if (statDefinition.getSoftCap() > 0) {
            result = Stat.softCap(result, new BigNumber(statDefinition.getSoftCap()));
        }

        result.setMin(new BigNumber(statDefinition.getMinValue()));
        result.setMax(new BigNumber(statDefinition.getMaxValue()));

        return result;
    }

    public void registerEnrichingProvider(EnrichingStatsProvider provider) {
        enrichingProviders.add(provider);
        enrich(provider);
    }

    private void enrich(EnrichingStatsProvider provider) {
        provider.getStats().forEach(this::enrich);
        provider.getStatRanges().forEach(this::enrich);
    }

    public void enrich(StatRangeSet statRangeSet) {
        for (StatRange<?> range : statRangeSet.getStats()) {
            getStatDefinition(range.getName()).ifPresentOrElse(
                    statDefinition -> {
                        range.setDisplayName(statDefinition.getDisplayName());
                        range.setTextDisplay(statDefinition.getTextDisplay());
                        range.setSoftCap(statDefinition.getSoftCap());
                    },
                    () -> log.warn("No stat found for name: {}", range.getName())
            );
        }
    }

    public void enrich(HasStats hasStats) {
        // getStats() may hand back copies, so enrich the stats the object keeps.
        hasStats.getRawStats().forEach(this::enrich);
    }

    public void enrich(Stat stat) {
        getStatDefinition(stat.getName()).ifPresentOrElse(
                statDefinition -> {
                    stat.setDisplayName(statDefinition.getDisplayName());
                    stat.setTextDisplay(statDefinition.getTextDisplay());
                },
                () -> log.warn("No stat found for name: {}", stat.getName())
        );
    }

    /**
     * Brings a loaded game object's stored stats back onto its definition: clamped to the range the
     * definition rolls them from, then enriched from {@code stat.yml}.
     *
     * <p>Both steps have to write to {@link HasStats#getRawStats()} rather than {@code getStats()},
     * which is a derived view, and the order matters - {@code enrich} fills the display fields that
     * {@code StatRangeSet#normalize} also writes, so it has to run last to be the one that decides.
     * Keeping the pair here makes that order something callers cannot get wrong.
     *
     * <p>A clamp is a write to data the player owns, so it is logged. Anything above the range is a
     * stat that drifted in the config, or one written by a version that persisted the derived view
     * and re-applied the awakening bonus on every load; either way the stored value is about to change
     * and an operator should be able to see that it did.
     */
    public void normalize(HasStats hasStats, StatRangeSet statRangeSet) {
        Map<Stat, Double> stored = new IdentityHashMap<>();
        hasStats.getRawStats().forEach(stat -> stored.put(stat, stat.getValue()));

        statRangeSet.normalize(hasStats.getRawStats());

        for (Stat stat : hasStats.getRawStats()) {
            Double previous = stored.get(stat);
            if (previous != null && previous != stat.getValue()) {
                // Only the bound that bit: a value above the range means the value drifted, below it
                // means it was lowered. Which one is the difference between a repair and a truncation.
                statRangeSet.findRange(stat).ifPresent(range -> log.warn(
                        "Stored stat clamped to its definition range. stat={}, storedValue={}, clampedValue={}, bound={}",
                        stat.getName(), previous, stat.getValue(), range.getValue()));
            }
        }

        enrich(hasStats);
    }

    public void registerStatRecalculatedListener(StatRecalculatedListener<SimulatorPlayer> listener) {
        statRecalculatedListeners.add(listener);
    }

}
