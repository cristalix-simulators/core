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

import java.util.Optional;

public class StatService {

    private final ConfigSupplier<StatConfig> statConfig;

    public StatService(ConfigSupplier<StatConfig> statConfig) {
        this.statConfig = statConfig;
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

    public void enrich(GameObjectConfig config) {
        for (GameObjectDefinition<?> definition : config.getDefinitions()) {
            if (definition instanceof HasStatsDefinition hasStatsDefinition) {
                enrich(hasStatsDefinition);
            }
        }
    }

    public void enrich(HasStatsDefinition definition) {
        StatRangeSet stats = definition.getStats();
        for (StatRange<?> range : stats.getStats()) {
            getStatDefinition(range.getName()).ifPresent(statDefinition -> {
                range.setDisplayName(statDefinition.getDisplayName());
                range.setTextureDisplay(statDefinition.getTextureDisplay());
            });
        }
    }

    public void enrich(HasStats hasStats) {
        for (Stat stat : hasStats.getStats()) {
            getStatDefinition(stat.getName()).ifPresent(statDefinition -> {
                stat.setDisplayName(statDefinition.getDisplayName());
                stat.setTextureDisplay(statDefinition.getTextureDisplay());
            });
        }
    }

}
