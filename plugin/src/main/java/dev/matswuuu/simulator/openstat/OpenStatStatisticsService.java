package dev.matswuuu.simulator.openstat;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.openstat.config.OpenStatConfig;
import dev.matswuuu.simulator.openstat.config.OpenStatStatisticDefinition;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cristalix.core.openstat.IOpenStatService;
import ru.cristalix.core.openstat.game.GameContext;
import ru.cristalix.core.openstat.game.container.GamePlayerStatisticsContainer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Pushes configured {@link SimulatorPlayer} statistics of all online players to OpenStat.
 * Must be called from the server main thread, where player statistics are mutated.
 */
@Slf4j
public class OpenStatStatisticsService {

    public static final long TICK_INTERVAL_TICKS = 20 * 60;

    private final IOpenStatService openStatService;
    private final ConfigSupplier<OpenStatConfig> config;
    private final String seasonKey;

    public OpenStatStatisticsService(IOpenStatService openStatService,
                                     ConfigSupplier<OpenStatConfig> config,
                                     String seasonKey) {
        this.openStatService = openStatService;
        this.config = config;
        this.seasonKey = seasonKey;
    }

    public void tick() {
        OpenStatConfig openStatConfig = config.get();
        List<OpenStatStatisticDefinition> definitions = openStatConfig.getStatistics();
        if (definitions.isEmpty()) {
            return;
        }

        GameContext gameContext = createGameContext(openStatConfig);
        List<GamePlayerStatisticsContainer> containers = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            if (simulatorPlayer == null) {
                continue;
            }

            Map<String, Double> statistics = new HashMap<>();
            for (OpenStatStatisticDefinition definition : definitions) {
                statistics.put(definition.getKey(), simulatorPlayer.getStatistic(definition.getStatistic()).toDouble());
            }

            containers.add(new GamePlayerStatisticsContainer(simulatorPlayer.getId(), gameContext, statistics));
        }

        send(containers);
    }

    private GameContext createGameContext(OpenStatConfig openStatConfig) {
        return new GameContext(openStatConfig.getModeKey(), openStatConfig.getSubModeKey(), seasonKey);
    }

    private void send(List<GamePlayerStatisticsContainer> containers) {
        if (containers.isEmpty()) {
            return;
        }

        try {
            openStatService.writeGamePlayerStatistics(containers);
        } catch (RuntimeException e) {
            log.error("Failed to write OpenStat statistics. players={}", containers.size(), e);
        }
    }

}
