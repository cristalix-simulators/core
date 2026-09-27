package dev.matswuuu.simulator.stat;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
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
    }

    private BigNumber getNormalizedValue(Stat stat, BigNumber result) {
        StatDefinition statDefinition = requireStatDefinition(stat.getName());
        result = result.copy();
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
                        range.setTextureDisplay(statDefinition.getTextureDisplay());
                    },
                    () -> log.warn("No stat found for name: {}", range.getName())
            );
        }
    }

    public void enrich(HasStats hasStats) {
        hasStats.getStats().forEach(this::enrich);
    }

    public void enrich(Stat stat) {
        getStatDefinition(stat.getName()).ifPresentOrElse(
                statDefinition -> {
                    stat.setDisplayName(statDefinition.getDisplayName());
                    stat.setTextureDisplay(statDefinition.getTextureDisplay());
                },
                () -> log.warn("No stat found for name: {}", stat.getName())
        );
    }

}
