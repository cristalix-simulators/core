package dev.matswuuu.simulator.leaderboard;

import gg.cristalix.wada.component.board.data.Board;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;
import ru.cristalix.core.statistic.StatisticPeriod;

import java.time.Duration;
import java.util.*;

@Builder
@Data
public class Leaderboard {

    private final Set<UUID> hiddenPlayers;
    private final Duration updateInterval;
    private final StatisticPeriod statisticPeriod;
    private final String criterion;
    private final int entriesLimit;
    private final LeaderboardFormat format;
    private final Board board;

    @Builder.Default
    private Map<UUID, Long> playerRanks = Collections.emptyMap();
    private long nextUpdate;

    public boolean shouldUpdate() {
        return System.currentTimeMillis() >= nextUpdate;
    }

    public long getPlayerRank(UUID playerId) {
        return playerRanks.getOrDefault(playerId, -1L);
    }

}
