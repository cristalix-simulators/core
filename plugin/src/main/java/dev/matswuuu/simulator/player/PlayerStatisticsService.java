package dev.matswuuu.simulator.player;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.statistics.StatisticsKey;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.PlayTimeRequirement;
import dev.matswuuu.simulator.requirement.listener.RequirementListener;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Map;

public class PlayerStatisticsService {

    private static final long MILLIS_PER_MINUTE = 60_000;

    private final RequirementService requirementService;

    public PlayerStatisticsService(RequirementService requirementService) {
        this.requirementService = requirementService;
    }

    /**
     * Adds play time to every online player and credits {@link PlayTimeRequirement} progress with
     * every whole minute of the statistic that the addition crossed.
     */
    public void updatePlaytime(int millis) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            long before = simulatorPlayer.getStatistic(StatisticsKey.PLAYTIME).toLong();
            simulatorPlayer.incrementStatistic(StatisticsKey.PLAYTIME, new BigNumber(millis));
            long minutes = (before + millis) / MILLIS_PER_MINUTE - before / MILLIS_PER_MINUTE;
            if (minutes <= 0) {
                continue;
            }
            requirementService.callListeners(simulatorPlayer, PlayTimeRequirement.class,
                    new RequirementListener.Context(Map.of(PlayTimeRequirement.MINUTES, new BigNumber(minutes))));
        }
    }

}
