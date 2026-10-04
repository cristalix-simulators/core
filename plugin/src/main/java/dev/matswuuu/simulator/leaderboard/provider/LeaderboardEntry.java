package dev.matswuuu.simulator.leaderboard.provider;

import java.util.List;
import java.util.UUID;

/**
 * One player's row on a leaderboard, as produced by a {@link LeaderboardDataProvider}.
 *
 * @param playerId the player this row belongs to
 * @param rank     the player's rank, or a negative value when the player is outside the board
 * @param cells    the rendered cells, index-aligned to the leaderboard's declared columns
 *                 <em>that this provider serves</em> — not to all of them. A provider serving columns
 *                 0 and 2 returns two cells. Use
 *                 {@link LeaderboardDataProvider#getSupportedColumns} on both sides so the two
 *                 never disagree about which columns those are.
 */
public record LeaderboardEntry(UUID playerId, long rank, List<String> cells) {

}
