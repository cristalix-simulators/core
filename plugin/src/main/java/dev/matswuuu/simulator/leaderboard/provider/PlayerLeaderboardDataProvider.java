package dev.matswuuu.simulator.leaderboard.provider;

import dev.matswuuu.simulator.leaderboard.Leaderboard;
import dev.matswuuu.simulator.leaderboard.LeaderboardColumnDefinition;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.extern.slf4j.Slf4j;
import ru.cristalix.core.data.IPlayerDataService;
import ru.cristalix.core.database.FindOptions;
import ru.cristalix.core.database.document.IDocument;
import ru.cristalix.core.database.nosql.INoSQLDatabase;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Serves every leaderboard column read out of a field path inside the player document.
 *
 * <p>The collection is not configured anywhere: it comes from {@link IPlayerDataService#getCollectionName()},
 * which is the same source the rest of the player data is written to. Taking the dependency rather
 * than a collection name is what keeps the two from drifting — a leaderboard reading a copy of the
 * player documents would rank yesterday's numbers, with nothing to say so.
 *
 * <p><b>{@code period} is deliberately ignored.</b> A statistic is read per sub-server and per period
 * because a statistic document is keyed that way; a player document has no period axis at all, so a
 * period on one of these columns would describe nothing and could not be checked for consistency
 * either. It is not read at all — not even to validate it.
 *
 * <p><b>{@code bigNumber} columns.</b> A {@link BigNumber} serialises to a {@code {mantissa, exponent}}
 * object, and the two halves have to be read and ordered together: the value is
 * {@code mantissa * 10^exponent}, which no single field holds. A column declaring
 * {@link LeaderboardColumnDefinition#isBigNumber()} therefore has its value composed by
 * {@link PlayerDocumentValues#bigNumberAt(IDocument, String)} and is ranked in Java by
 * {@link PlayerDocumentValues#rankByBigNumber}, because the database cannot order it — see
 * {@link #loadEntries(Leaderboard)}, which is the authority on why. A column that does not declare the
 * flag is a plain number, ranked by Mongo as before.
 *
 * <p><b>Config-authoring caveats.</b> A path has to resolve to a number for its column to render
 * anything, and a <em>plain</em> column's ranking happens in Mongo over the raw stored value, so a
 * plain path onto a string or an object is neither rejected nor caught here: it orders by whatever Mongo
 * compares those values as. That is what {@link #validate} rejects for {@code statistics}, which is
 * where the player document really does hold BigNumbers — deliberately, as a routing decision rather
 * than because this provider could not rank them.
 *
 * <p>Player documents are built by Jackson and reloaded with {@code createDocument().fromJson(...)},
 * so the stored shape is genuinely nested BSON: {@code rebirthStore} is a sub-document, not a key
 * with a dot in it. {@link ru.cristalix.core.database.document.IDocument#get(String, Class)} is a
 * plain lookup in the top-level map and does not walk a dotted key — {@code get("a.b", ...)} answers
 * {@code null} for a nested value, silently — so paths are walked segment by segment, in
 * {@link PlayerDocumentValues}.
 */
@Slf4j
public class PlayerLeaderboardDataProvider implements LeaderboardDataProvider {

    public static final String KEY = "player_document";

    /**
     * Field holding the player's own id, as a UUID string.
     *
     * <p>Not {@code _id}: that is Mongo's own object id, a different thing entirely, and one that
     * names no player.
     */
    private static final String PLAYER_ID_KEY = "id";

    /**
     * Root of the {@code statistics} map, rejected in {@link #validate}.
     */
    private static final String STATISTICS_PATH = "statistics";

    private static final String PATH_SEPARATOR = ".";

    private final IPlayerDataService playerDataService;

    public PlayerLeaderboardDataProvider(IPlayerDataService playerDataService) {
        this.playerDataService = playerDataService;
    }

    @Override
    public String getKey() {
        return KEY;
    }

    /**
     * Rejects a player document column with no path, and one pointed at {@code statistics}.
     *
     * <p>Validated here rather than with bean-validation annotations because
     * {@link LeaderboardColumnDefinition} is shared with providers whose columns have no path — a
     * display name column must not be forced to declare one.
     *
     * <p><b>The {@code statistics} rejection is a routing decision, not a limitation.</b>
     * {@link LeaderboardColumnDefinition#isBigNumber()} exists now, and a statistics path declared with
     * it would be read and ranked correctly. It is refused anyway: statistics are a per-sub-server,
     * per-period quantity and {@link PlayerStatisticsLeaderboardDataProvider} is what reads them the
     * way they are kept, so a {@code player_document} column naming one is an author who has picked
     * the provider that cannot honour the path rather than one who has picked the wrong shape. Routing
     * it here would leave a board ranking the cached copy of today's numbers and calling it a statistic,
     * with nothing to say that the period was silently ignored. The check is about where statistics
     * belong, and it is deliberately confined to this root: other {@link BigNumber} paths are readable
     * and rankable through {@code bigNumber} and are not rejected.
     */
    @Override
    public void validate(LeaderboardColumnDefinition column, LeaderboardColumnDefinition rankColumn) {
        String path = column.getPath();
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException(
                    "Player document leaderboard column must declare a path. path=%s".formatted(path));
        }
        if (path.equals(STATISTICS_PATH) || path.startsWith(STATISTICS_PATH + PATH_SEPARATOR)) {
            throw new IllegalArgumentException(
                    ("Player document leaderboard column must not read '%s', which is kept per sub-server and period "
                            + "and therefore belongs to the provider that owns it; use provider '%s' instead. path=%s")
                            .formatted(STATISTICS_PATH, PlayerStatisticsLeaderboardDataProvider.KEY, path));
        }
    }

    /**
     * Ranks the whole board with one query against the player collection, and fills every column this
     * provider serves off the documents that query returned.
     *
     * <p>One query, not one per column, and the same reason the statistics provider fetches once:
     * every column reads a path out of the document the ranking column already fetched, and a second
     * query for the same player would answer with a possibly different snapshot.
     *
     * <p>Both shapes of ranking column query the same documents and restrict to those that
     * <em>have</em> the ranking path: Mongo sorts a missing field as null and orders nulls last, which
     * would otherwise let every player who has never had this value take a slot on a board sized for the
     * players who have. What they do with the answer differs, and both branches are below.
     *
     * <p><b>A plain-number ranking column is ranked by Mongo.</b> One descending key on the path and a
     * {@code limit} of {@code entriesLimit}, which is what keeps this pass a bounded top-N query instead
     * of a read of the whole collection. No {@code skip}: this is the top of the board, not a page of it.
     * Ranks are then assigned here, over the rows that survive id recovery, rather than taken from the
     * response position: nothing says a response is iterated in its sort order, and a dropped row must
     * not leave a hole — a board reading 1, 3 because place 2 was unnameable is a board whose ranks
     * disagree with its rows.
     *
     * <p><b>A {@link BigNumber} ranking column is ranked here, in Java, because Mongo cannot express the
     * order — and not only because the value is two fields.</b> A single key on the path cannot order
     * these documents at all, because the path holds an object rather than a number, so the natural
     * answer is a compound key of {@code path.exponent} then {@code path.mantissa}. That key is correct
     * in principle — {@link BigNumber}'s constructor normalises the pair, pinning the mantissa to
     * {@code [1, 10)}, so the exponent is the magnitude and the exponent gap outweighs every mantissa —
     * <b>and Mongo may still apply the two halves in the other order.</b> {@link IDocument} stores its
     * entries in a hash map ({@link IDocument#toMap()} answers an
     * {@code it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap}) and
     * {@code MongoDatabase#toDocument} copies that map straight into the driver document, so the order
     * the two keys reach Mongo in is decided by <em>string hashing</em> rather than by insertion order.
     * Measured across sixteen paths it is deterministic and it is wrong for half of them: paths such as
     * {@code rebirthStore.rebirth}, {@code battlePassStore.points} and {@code inventory.items.other} reach
     * Mongo mantissa-first, and a mantissa-first order puts {@code 1E18} behind {@code 9E17} while
     * displaying both numbers correctly. A board wrong for half of all paths, with nothing logged.
     *
     * <p><b>So the query here carries no sort and no limit at all</b> — the two-argument {@code find},
     * which is how that absence is expressed, rather than an options document whose keys are empty. The
     * order is then decided by {@link PlayerDocumentValues#rankByBigNumber}, the one implementation
     * {@link PlayerResourceLeaderboardDataProvider} shares, and the {@code limit} is applied after it,
     * where it means what it says. A limit on the query would spend the whole entries limit on whichever
     * documents the database happened to answer first, so the actual leaders would never be read at all
     * — the leaders are exactly the rows that cannot be guessed from the response order.
     *
     * <p><b>What is dropped, and why ranks stay contiguous.</b> A row whose id cannot be recovered is
     * dropped, for the same reason as on the plain path. So is a row whose {@link BigNumber} is missing
     * or malformed: it has no score, so it cannot be ranked, and a row that cannot be ranked must not be
     * given a place on a board of players who really do have the value. Either way the surviving rows are
     * numbered 1..N after the sort, so neither a dropped row nor the truncation leaves a hole.
     */
    @Override
    public CompletableFuture<List<LeaderboardEntry>> loadEntries(Leaderboard leaderboard) {
        List<LeaderboardColumnDefinition> columns = getSupportedColumns(leaderboard);
        LeaderboardColumnDefinition rankColumn = requireRankColumn(leaderboard, columns);
        String path = rankColumn.getPath();
        String boardKey = leaderboard.getBoard().getKey();
        INoSQLDatabase database = playerDataService.getDatabase();
        String collection = playerDataService.getCollectionName();

        IDocument query = database.createDocument().exists(path, true);
        if (!rankColumn.isBigNumber()) {
            FindOptions options = FindOptions.builder()
                    .limit(leaderboard.getEntriesLimit())
                    .sort(database.createDocument().put(path, -1))
                    .build();
            return database.find(collection, query, options)
                    .thenApply(rows -> rankedByResponseOrder(columns, rows, boardKey, path));
        }
        return database.find(collection, query)
                .thenApply(rows -> PlayerDocumentValues.rankByBigNumber(
                        bigNumberRows(columns, rows, boardKey, path), leaderboard.getEntriesLimit()));
    }

    /**
     * The rows the database returned, in the order it returned them, as board entries numbered 1..N.
     *
     * <p>The order is the database's, which is the contract for a plain ranking column: this provider
     * asked for the top N sorted descending and got them, and re-sorting here would only be able to
     * disagree with the answer it was given.
     */
    private List<LeaderboardEntry> rankedByResponseOrder(List<LeaderboardColumnDefinition> columns,
                                                          Collection<IDocument> rows,
                                                          String boardKey,
                                                          String path) {
        List<LeaderboardEntry> entries = new ArrayList<>(rows.size());
        for (IDocument row : rows) {
            UUID playerId = playerIdOf(row);
            if (playerId == null) {
                log.debug("Dropped leaderboard row with an unrecoverable player id. boardKey={}, path={}",
                        boardKey, path);
                continue;
            }
            entries.add(new LeaderboardEntry(playerId, entries.size() + 1L, formatCells(columns, row)));
        }
        return entries;
    }

    /**
     * Every row that can be scored for a {@link BigNumber} ranking column, with its value still to be
     * ordered by {@link PlayerDocumentValues#rankByBigNumber}.
     *
     * <p>The value is read from the ranking path and kept as the {@link BigNumber} rather than a
     * {@code double}: the cells are rendered from the same value, and the ordering has to be the numeric
     * one, which is past {@code double} range for exactly the magnitudes a {@code BigNumber} column exists
     * to hold.
     */
    private List<PlayerDocumentValues.RankedRow> bigNumberRows(List<LeaderboardColumnDefinition> columns,
                                                                Collection<IDocument> response,
                                                                String boardKey,
                                                                String path) {
        List<PlayerDocumentValues.RankedRow> rows = new ArrayList<>(response.size());
        for (IDocument row : response) {
            UUID playerId = playerIdOf(row);
            if (playerId == null) {
                log.debug("Dropped leaderboard row with an unrecoverable player id. boardKey={}, path={}",
                        boardKey, path);
                continue;
            }
            BigNumber value = PlayerDocumentValues.bigNumberAt(row, path);
            if (value == null) {
                log.debug("Dropped leaderboard row without a rankable BigNumber at the ranking path. "
                        + "boardKey={}, path={}", boardKey, path);
                continue;
            }
            rows.add(new PlayerDocumentValues.RankedRow(playerId, value, formatCells(columns, row)));
        }
        return rows;
    }

    /**
     * Fills this provider's columns for players already on the board.
     *
     * <p>{@link IPlayerDataService#requestCachedData(UUID)} is used rather than
     * {@code requestData(Player)} for two reasons. It takes a {@link UUID}, so the whole read needs
     * no Bukkit player — the refresh path only ever has ids — and it is synchronous, being a cache
     * lookup and a copy of the cached document, so there is nothing to wait for and completing inline
     * keeps each entry consistent with the id it was requested for.
     *
     * <p>The id comes from the argument, not from the document: the requested player is by definition
     * the player the cell belongs to, and reading the id back out of a cached document that has not
     * been re-saved since some earlier point would key the row to whoever it used to be.
     */
    @Override
    public CompletableFuture<Map<UUID, LeaderboardEntry>> loadEntries(Leaderboard leaderboard,
                                                                      Collection<UUID> playerIds) {
        List<LeaderboardColumnDefinition> columns = getSupportedColumns(leaderboard);

        Map<UUID, LeaderboardEntry> entries = new LinkedHashMap<>();
        for (UUID playerId : playerIds) {
            IDocument document = playerDataService.requestCachedData(playerId);
            if (document == null) {
                continue;
            }
            entries.put(playerId, new LeaderboardEntry(playerId, leaderboard.getPlayerRank(playerId),
                    formatCells(columns, document)));
        }
        return CompletableFuture.completedFuture(entries);
    }

    /**
     * Recovers the player's id from the document's own {@code id} field, or {@code null}.
     *
     * <p>Parsed here rather than through {@link IDocument#getUUID(String)} so the absent and the
     * unparseable case are one answer between them: both mean a row that cannot be attributed to a
     * player, and neither may reach the rank map, where a null key poisons every later lookup and
     * makes {@code getPlayerRank} throw instead of answering -1.
     */
    private UUID playerIdOf(IDocument document) {
        String id = document.getString(PLAYER_ID_KEY);
        if (id == null) {
            return null;
        }
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Renders one cell per served column, in {@code columns} order.
     *
     * <p>The cell count equals the number of columns this provider serves, which is the assembler's
     * index contract: a board may declare several {@code player_document} columns, and one that
     * emitted a single cell regardless would render every column past the first blank with nothing
     * reporting it, because Wada carries no per-row column count.
     *
     * <p>A {@link BigNumber} column reaches the format as the {@code double} its value converts to,
     * deliberately, and this is the ceiling: {@link dev.matswuuu.simulator.leaderboard.LeaderboardFormat}
     * takes a {@link Number} and every one of its variants is {@code double}-based, so a
     * {@code BigNumber} past roughly {@code 1.8e308} becomes {@link Double#POSITIVE_INFINITY} and is
     * rendered as that — {@code Infinity} under {@code RAW_NUMBER}, and the symbol
     * {@link java.text.DecimalFormat} prints for it under the other two. Substituting
     * {@link BigNumber#format} here would avoid it, and would also make a {@code bigNumber} column
     * format differently from an identical {@code player_statistics} column reading the same number,
     * which is a worse inconsistency than a documented one. A column whose magnitudes reach that far
     * wants {@link dev.matswuuu.simulator.leaderboard.LeaderboardFormat#SHORT_NUMBER}, which keeps a
     * human-scale rendering for as long as a double can hold the value at all.
     */
    private List<String> formatCells(List<LeaderboardColumnDefinition> columns, IDocument document) {
        List<String> cells = new ArrayList<>(columns.size());
        for (LeaderboardColumnDefinition column : columns) {
            Number value = readNumber(document, column);
            cells.add(value == null ? "" : column.getFormat().format(new BigNumber(value.doubleValue())));
        }
        return cells;
    }

    /**
     * The column's numeric value, or {@code null} when it is absent or not a number.
     *
     * <p>Handing {@code null} to the format is what the blank cell is: every
     * {@link dev.matswuuu.simulator.leaderboard.LeaderboardFormat} variant dereferences its argument
     * immediately, so a missing value has to be caught here or it takes every other row of the board
     * down rather than its own.
     */
    private Number readNumber(IDocument document, LeaderboardColumnDefinition column) {
        String path = column.getPath();
        if (!column.isBigNumber()) {
            return PlayerDocumentValues.numberAt(document, path);
        }
        BigNumber value = PlayerDocumentValues.bigNumberAt(document, path);
        return value == null ? null : value.toDouble();
    }

    /**
     * Resolves the single column that orders the board.
     *
     * <p>{@code LeaderboardService} validates this when the leaderboard is loaded; repeating it here
     * is a cheap second line, because a wrong guess there silently ranks by the wrong path rather
     * than failing loudly.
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