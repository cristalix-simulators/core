package dev.matswuuu.simulator.leaderboard;

import dev.matswuuu.simulator.leaderboard.config.LeaderboardColumnDefinition;
import dev.matswuuu.simulator.leaderboard.config.LeaderboardDefinition;
import gg.cristalix.wada.component.board.data.Board;
import lombok.Builder;
import lombok.Data;

import java.time.Duration;
import java.util.*;

/**
 * A leaderboard resolved from a {@link LeaderboardDefinition} and ready to be written to a
 * {@link Board}.
 *
 * <p>Every column's values come from the {@link dev.matswuuu.simulator.leaderboard.provider.LeaderboardDataProvider}
 * it names, so this object carries no criterion, period or format of its own - it only says which
 * columns exist, in which order, and who is hidden.
 */
@Builder
@Data
public class Leaderboard {

    private final List<LeaderboardColumnDefinition> columns;
    private final Set<UUID> hiddenPlayers;
    private final Duration updateInterval;
    private final int entriesLimit;
    private final boolean showSelfContent;
    private final Set<Board> boards;

    @Builder.Default
    private Map<UUID, Long> playerRanks = Collections.emptyMap();
    private long nextUpdate;

    public boolean shouldUpdate() {
        return System.currentTimeMillis() >= nextUpdate;
    }

    /**
     * The player's place on this board, or {@code -1} when they are not on it.
     *
     * <p>{@code -1} is what self content is sent with for an unranked player, so it must stay
     * negative rather than collapsing to zero: the client reads it as "no place", not "place 0".
     */
    public long getPlayerRank(UUID playerId) {
        return playerRanks.getOrDefault(playerId, -1L);
    }

}
