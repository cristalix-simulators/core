package dev.matswuuu.simulator.leaderboard.provider;

import dev.matswuuu.simulator.leaderboard.Leaderboard;
import dev.matswuuu.simulator.leaderboard.config.LeaderboardColumnDefinition;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Supplies the values behind one or more of a leaderboard's columns.
 *
 * <p>{@code LeaderboardService} resolves a provider per column: every column names a {@link #getKey()}
 * in config, and the service asks that provider for the column's cells. A leaderboard may therefore
 * mix providers freely — the built-in display name column next to a statistics column, or two
 * statistics columns with different criteria.
 *
 * <p>The two {@code loadEntries} overloads exist because the two call sites genuinely differ. The
 * ranking column is the one place that discovers who is on the board at all, so it takes no ids and
 * its entry order <em>is</em> the rank order. Every other column is filled in for a player set that
 * the ranking column has already established, and must key its result by player id rather than by
 * order — providers are free to resolve their ids concurrently and in any order.
 *
 * <p>Implementations run off the main thread and may be called concurrently by several leaderboards
 * at once, so they must not hold mutable per-leaderboard state.
 */
public interface LeaderboardDataProvider {

    /**
     * Registry key, matched against {@link LeaderboardColumnDefinition#getProvider()}. Two providers
     * sharing a key is a configuration error the service rejects when the leaderboard is built.
     */
    String getKey();

    default boolean supports(LeaderboardColumnDefinition column) {
        return getKey().equals(column.getProvider());
    }

    /**
     * The leaderboard columns this provider is responsible for, in declaration order.
     *
     * <p>Both a provider and the service call this, which is what keeps a provider's {@code cells}
     * list and the service's row assembly describing the same columns in the same order.
     */
    default List<LeaderboardColumnDefinition> getSupportedColumns(Leaderboard leaderboard) {
        return getSupportedColumns(leaderboard.getColumns());
    }

    /**
     * The same answer as {@link #getSupportedColumns(Leaderboard)}, from a bare column list.
     *
     * <p>Split out so row assembly can ask a provider which columns it serves without holding a
     * {@link Leaderboard} at all. The leaderboard exists only to carry the columns here, and the
     * assembly has no business touching the Wada board behind it — which is what makes the assembly
     * reachable from a test while every one of its real callers is not.
     */
    default List<LeaderboardColumnDefinition> getSupportedColumns(List<LeaderboardColumnDefinition> columns) {
        return columns.stream()
                .filter(this::supports)
                .toList();
    }

    /**
     * Discovers the players on the board and loads their cells. Called only for the ranking column's
     * provider — the service uses the returned order as the board's row order and the returned ranks
     * as the players' ranks.
     */
    CompletableFuture<List<LeaderboardEntry>> loadEntries(Leaderboard leaderboard);

    /**
     * Loads cells for players already placed on the board, keyed by player id. Players the provider
     * has no data for may be absent from the map; the service renders an empty cell for them.
     *
     * <p>A provider may fail three ways and all three are contained by the caller: by throwing before
     * it hands back a future, by returning a future that completes exceptionally, or by answering
     * {@code null}. The last one is contained exactly as the first is, so a provider that has no future
     * to give costs its own columns for one pass rather than aborting the whole cycle and leaving every
     * other column of the same board unwritten.
     */
    CompletableFuture<Map<UUID, LeaderboardEntry>> loadEntries(Leaderboard leaderboard,
                                                                Collection<UUID> playerIds);

    /**
     * Rejects a column of this provider that is not configured the way this provider needs, at
     * leaderboard build time rather than at first use.
     *
     * <p>Only meaningful for a provider whose columns carry configuration of their own - a criterion
     * that must be declared, a period that has to agree with the ranking column's. {@code null} is the
     * right answer for a provider whose columns need nothing, which is why this is a default: the
     * service asks every column's own provider instead of branching on provider keys, so adding a kind
     * of column really is a new provider plus a config key and never a change in the service.
     *
     * <p>A rejected column is reported by throwing {@link IllegalArgumentException}, whose message the
     * caller re-reports with the board key appended - {@link LeaderboardColumnDefinition} does not carry
     * the key, and without it a failure cannot be traced to the config that caused it.
     */
    default void validate(LeaderboardColumnDefinition column, LeaderboardColumnDefinition rankColumn) {
    }

}
