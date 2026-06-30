package dev.matswuuu.simulator.stat;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.stat.config.StatConfig;
import dev.matswuuu.simulator.stat.config.StatDefinition;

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

}