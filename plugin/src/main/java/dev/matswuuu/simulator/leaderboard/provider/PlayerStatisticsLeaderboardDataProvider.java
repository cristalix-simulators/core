package dev.matswuuu.simulator.leaderboard.provider;

import dev.matswuuu.simulator.leaderboard.Leaderboard;
import dev.matswuuu.simulator.leaderboard.LeaderboardColumnDefinition;
import lombok.extern.slf4j.Slf4j;
import ru.cristalix.core.database.document.IDocument;
import ru.cristalix.core.statistic.IPlayerStatisticService;
import ru.cristalix.core.statistic.StatisticPeriod;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

/**
 * Serves every leaderboard column backed by a player statistic.
 *
 * <p>One {@link IPlayerStatisticService#requestRating(String, int, StatisticPeriod)} call covers all
 * of this provider's columns on a leaderboard, not just the ranking one. That is a property of the
 * statistic document rather than of this class: the implementation stores one
 * {@code Map<criterionName, value>} per sub-server and {@link StatisticPeriod}, so the caller's
 * criterion only decides which map gets read — the map handed back holds <em>every</em> criterion
 * stored for that period. This is why a criterion is read with a plain
 * {@link IDocument#get(String, Class)} on a top-level key and why every column must share the
 * ranking column's period; a column on another period would read a value that was never fetched.
 *
 * <p>Rows also carry their player id only as the {@code _id} marker, which the service appends to
 * the period map. {@link IDocument#getUUID(String)} returns {@code null} when that marker is missing
 * or unparseable, so it is the single point where an unusable row is recognised and dropped rather
 * than rendered.
 */
@Slf4j
public class PlayerStatisticsLeaderboardDataProvider implements LeaderboardDataProvider {

    public static final String KEY = "player_statistics";

    /**
     * Marker the statistic service appends to each returned period document holding the player's id.
     */
    private static final String PLAYER_ID_KEY = "_id";

    private final IPlayerStatisticService statisticService;

    public PlayerStatisticsLeaderboardDataProvider(IPlayerStatisticService statisticService) {
        this.statisticService = statisticService;
    }

    @Override
    public String getKey() {
        return KEY;
    }

    /**
     * Rejects a statistics column that could never read a value: one with no criterion, and one whose
     * period is not the ranking column's.
     *
     * <p>Validated here rather than with bean-validation annotations because
     * {@link LeaderboardColumnDefinition} is shared with providers whose columns have no criterion and
     * no meaningful period - a display name column must not be forced to declare either.
     *
     * <p>The ranking column's period is checked for absence first, and gets its own message. It was
     * {@code @NotNull} when it was a field of {@code LeaderboardDefinition}, so an author who forgets
     * {@code period} on every column used to be stopped by config validation; with the check being an
     * equality against itself, {@code null != null} is false and the whole layout passed - leaving
     * {@code requestRating} to dereference the missing period (the Mongo implementation calls
     * {@link StatisticPeriod#name()} while building the sort document) and kill the board once per
     * cycle, with no error naming the config at all. The ranking column is rejected first so that a
     * column whose own period is missing afterwards fails as the mismatch it is, rather than passing
     * because both sides are absent.
     */
    @Override
    public void validate(LeaderboardColumnDefinition column, LeaderboardColumnDefinition rankColumn) {
        if (rankColumn.getPeriod() == null) {
            throw new IllegalArgumentException(
                    "Statistic leaderboard ranking column must declare a period. period=%s, criterion=%s"
                            .formatted(rankColumn.getPeriod(), rankColumn.getCriterion()));
        }
        if (column.getCriterion() == null || column.getCriterion().isBlank()) {
            throw new IllegalArgumentException(
                    "Statistic leaderboard column must declare a criterion. criterion=%s"
                            .formatted(column.getCriterion()));
        }
        // One statistics fetch returns the whole period map, so a column on a different period
        // would read a value that was never fetched and render as a zero with nothing to
        // explain it.
        if (column.getPeriod() != rankColumn.getPeriod()) {
            throw new IllegalArgumentException(
                    "Statistic leaderboard column period must match the ranking column period. period=%s, rankPeriod=%s"
                            .formatted(column.getPeriod(), rankColumn.getPeriod()));
        }
    }

    /**
     * Ranks every column this provider serves in one fetch.
     *
     * <p>The returned order is the board's row order, so rows are sorted by the rank the response
     * used as its map key rather than by the response's iteration order, which is not documented to
     * be rank order. That key is a 1-based row offset, not a score, so it is used verbatim as the
     * rank.
     *
     * <p>Exactly one {@code requestRating} call is made per pass: re-reading per column would be
     * wrong as well as wasteful, since the single response already carries every criterion of the
     * period.
     */
    @Override
    public CompletableFuture<List<LeaderboardEntry>> loadEntries(Leaderboard leaderboard) {
        List<LeaderboardColumnDefinition> columns = getSupportedColumns(leaderboard);
        LeaderboardColumnDefinition rankColumn = requireRankColumn(leaderboard, columns);
        String criterion = rankColumn.getCriterion();
        StatisticPeriod period = rankColumn.getPeriod();
        int limit = leaderboard.getEntriesLimit();
        String boardKey = leaderboard.getBoard().getKey();

        return statisticService.requestRating(criterion, limit, period)
                .thenApply(rating -> rating.entrySet().stream()
                        .sorted(Comparator.comparingLong(Map.Entry::getKey))
                        .flatMap(row -> toEntry(row.getKey(), row.getValue(), columns, boardKey))
                        .toList());
    }

    /**
     * Fills this provider's columns for players already on the board.
     *
     * <p>{@code requestRating(UUID, ...)} is deliberately not used, on either count: the ranking
     * overload asks for the top rows and the UUID overloads would be the natural per-player
     * variant, but the registered implementation ({@code MongoPlayerStatisticService}) throws
     * {@code RuntimeException("Not possible in this implementation, use RedisPlayerStatisticService")}
     * from every one of them.
     * {@link IPlayerStatisticService#requestCachedStatistic(UUID, StatisticPeriod)} is the only
     * per-player read that implementation supports.
     *
     * <p>That read is synchronous, which is also why the returned future is already complete rather
     * than completed on another executor: it is a cache lookup plus a copy of the cached document and
     * performs no I/O. It is not confined to an off-main-thread caller either - the refresh path is
     * off the main thread, but the player-join path reaches it on the main thread and calls it once per
     * board, which is why the read has to stay this cheap rather than the call site being cheap.
     * Completing inline additionally keeps each entry consistent with the id it was requested for, which
     * the contract requires anyway.
     */
    @Override
    public CompletableFuture<Map<UUID, LeaderboardEntry>> loadEntries(Leaderboard leaderboard,
                                                                     Collection<UUID> playerIds) {
        List<LeaderboardColumnDefinition> columns = getSupportedColumns(leaderboard);
        StatisticPeriod period = requireRankColumn(leaderboard, columns).getPeriod();

        Map<UUID, LeaderboardEntry> entries = new LinkedHashMap<>();
        for (UUID playerId : playerIds) {
            IDocument document = statisticService.requestCachedStatistic(playerId, period);
            if (document == null) {
                continue;
            }
            // The id comes from the argument rather than from document.getUUID("_id"): the cached
            // document is the raw period data and carries no _id marker, so reading it back would
            // yield null and drop every self row.
            entries.put(playerId, new LeaderboardEntry(playerId, leaderboard.getPlayerRank(playerId),
                    formatCells(columns, document)));
        }
        return CompletableFuture.completedFuture(entries);
    }

    /**
     * Converts one response row, or to nothing when its player id cannot be recovered.
     *
     * <p>A row without a recoverable id cannot be rendered — the cell belongs to a player the
     * service cannot name — and must not reach the rank map either, where a null key would poison
     * every later lookup for it. It is dropped and logged instead.
     */
    private Stream<LeaderboardEntry> toEntry(long rank,
                                            IDocument document,
                                            List<LeaderboardColumnDefinition> columns,
                                            String boardKey) {
        UUID playerId = document.getUUID(PLAYER_ID_KEY);
        if (playerId == null) {
            log.debug("Dropped leaderboard row with an unrecoverable player id. boardKey={}, rank={}", boardKey, rank);
            return Stream.empty();
        }
        return Stream.of(new LeaderboardEntry(playerId, rank, formatCells(columns, document)));
    }

    /**
     * Renders one cell per served column, in {@code columns} order.
     *
     * <p>A criterion the period map does not hold reads back as {@code null}. The value is
     * therefore checked before formatting rather than handed to {@link
     * dev.matswuuu.simulator.leaderboard.LeaderboardFormat#format(Number)} directly, which would
     * dereference it inside {@code NumberUtils} and throw. An empty cell is the truthful rendering
     * of "this player has no value for that statistic" — a blank cell rather than a missing row.
     *
     * <p>Only {@code document.get(criterion, ...)} is used. The document is flat, so
     * {@code getDocument(criterion)} and {@code keys()} would be reaching for nesting that does not
     * exist.
     */
    private List<String> formatCells(List<LeaderboardColumnDefinition> columns, IDocument document) {
        List<String> cells = new ArrayList<>(columns.size());
        for (LeaderboardColumnDefinition column : columns) {
            Number value = document.get(column.getCriterion(), Number.class);
            cells.add(value == null ? "" : column.getFormat().format(value));
        }
        return cells;
    }

    /**
     * Resolves the single column that orders the board.
     *
     * <p>{@code LeaderboardService} validates this when the leaderboard is loaded; repeating it here
     * is a cheap second line, because both this overload and the targeted one need the ranking
     * column's period and a wrong guess there silently renders the wrong numbers rather than
     * failing loudly.
     */
    private LeaderboardColumnDefinition requireRankColumn(Leaderboard leaderboard,
                                                          List<LeaderboardColumnDefinition> columns) {
        List<LeaderboardColumnDefinition> rankColumns = columns.stream()
                .filter(LeaderboardColumnDefinition::isRank)
                .toList();
        if (rankColumns.size() != 1) {
            throw new IllegalStateException(
                    "Leaderboard '%s' must declare exactly one ranking column served by provider '%s', found %d"
                            .formatted(leaderboard.getBoard().getKey(), KEY, rankColumns.size()));
        }
        return rankColumns.get(0);
    }

}
