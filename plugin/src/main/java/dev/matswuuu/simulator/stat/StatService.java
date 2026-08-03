package dev.matswuuu.simulator.stat;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.stat.config.StatConfig;
import dev.matswuuu.simulator.stat.config.StatDefinition;
import dev.matswuuu.simulator.stat.range.StatRange;
import dev.matswuuu.simulator.stat.range.StatRangeSet;

public class StatService {

    private final ConfigSupplier<StatConfig> statConfig;

    public StatService(ConfigSupplier<StatConfig> statConfig) {
        this.statConfig = statConfig;
    }

    public void registerStats(SimulatorPlayer simulatorPlayer) {
        for (StatDefinition statDefinition : statConfig.get().getStats()) {
            Stat stat = statDefinition.createStat();
            simulatorPlayer.registerStat(stat);
        }
    }

    public void enrich(GameObjectConfig config) {
        for (GameObjectDefinition<?> definition : config.getDefinitions()) {
            if (definition instanceof HasStatsDefinition) {
                enrich((HasStatsDefinition) definition);
            }
        }
    }

    public void enrich(HasStatsDefinition definition) {
        StatRangeSet stats = definition.getStats();
        for (StatRange<?> range : stats.getStats()) {
            resolve(range);
        }
    }

    public void resolve(StatRange<?> range) {
        for (StatDefinition statDefinition : statConfig.get().getStats()) {
            if (statDefinition.getName().equals(range.getName())) {
                range.setDisplayName(statDefinition.getDisplayName());
                range.setTextureDisplay(statDefinition.getTextureDisplay());
                return;
            }
        }
    }

}
