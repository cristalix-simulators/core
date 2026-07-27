package dev.matswuuu.simulator.player;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.statistics.StatisticsKey;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class PlayerStatisticsService {

    public void updatePlaytime(int seconds) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            simulatorPlayer.incrementStatistic(StatisticsKey.PLAYTIME, new BigNumber(seconds));
        }
    }

}
