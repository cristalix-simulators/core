package dev.matswuuu.simulator.leaderboard.provider;

import dev.matswuuu.simulator.leaderboard.Leaderboard;
import dev.matswuuu.simulator.leaderboard.LeaderboardColumnDefinition;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import lombok.extern.slf4j.Slf4j;
import ru.cristalix.core.data.IPlayerDataService;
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
 * Serves every leaderboard column read out of a named {@link dev.matswuuu.simulator.game.resource.GameResource}
 * in the player's inventory.
 *
 * <p>The collection is not configured anywhere: it comes from
 * {@link IPlayerDataService#getCollectionName()}, the same source the rest of the player data is
 * written to, for the reason {@link PlayerLeaderboardDataProvider} takes the dependency rather than a
 * collection name — a leaderboard reading a copy would rank yesterday's numbers with nothing to say so.
 *
 * <p><b>A resource is addressed by name because it has no address.</b>
 * {@link SimulatorPlayerInventory#getSection(String)} routes everything that is not an aura or a pet to
 * {@link SimulatorPlayerInventory#OTHER}, so every resource a player holds is an element of one array
 * at {@code inventory.items.other} — and an element is appended only the first time that player obtains
 * it ({@code SimulatorPlayer#addResource} merges into the existing one afterwards). The index a resource
 * sits at is therefore the order <em>that player</em> first got their resources, so there is no dotted
 * path that means "this player's money": {@code inventory.items.other.0.value} is a different resource
 * for a different player, and a board built on one would rank players by whatever they happened to pick
 * up first. The name is the only key that survives the storage order, which is why this provider exists
 * and why a column declares {@link LeaderboardColumnDefinition#getResource()} rather than a path.
 *
 * <p><b>Which is why this pass ranks in Java, and what that costs.</b> Mongo cannot sort by an
 * element predicate — there is no sort key meaning "the element of this array whose name is X" — so the
 * query can only ask for the documents that have the section at all, and the ordering has to happen
 * here: one refresh reads every player document holding any inventory item, making this provider's
 * ranking pass {@code O(players with items)} rather than a bounded top-N, and it runs off the main
 * thread on the board's update interval. That is the price of addressing a resource by name, and the
 * alternative is not cheaper: a fixed index would answer a different resource for a different player
 * and look right.
 *
 * <p><b>Why the query sets no {@code limit}.</b> Truncating before ranking correctly would spend the
 * whole entries limit on whichever players the database happened to return first, and the actual
 * leaders would never be read at all. The limit is applied after the sort, where it means what it says.
 *
 * <p><b>How the rows are ordered.</b> By {@link BigNumber#compareTo}, descending — which compares the
 * exponent before the mantissa, and that is the numeric order precisely because the constructor
 * normalises the pair: the mantissa is pinned to {@code [1, 10)} and the exponent is the magnitude, so
 * every exponent gap outweighs every mantissa. {@code 1E18} outranks {@code 9E17} here for the same
 * reason it must outrank it on a {@link PlayerLeaderboardDataProvider} {@code bigNumber} column, and for
 * the same price: the ordering stops being the numeric ordering the moment that normalisation changes.
 * That shared implementation is {@link PlayerDocumentValues#rankByBigNumber}, which both providers call,
 * so the two boards cannot disagree about how a {@code BigNumber} compares.
 *
 * <p>Never by the rendered value, and never by converting to a {@code double} to compare: the cells are
 * rendered from the same {@link BigNumber} the rows are ordered by, so ordering by them would tie the
 * board's order to the column's formatting, and a conversion would collapse every resource past roughly
 * {@code 1.8e308} onto {@link Double#POSITIVE_INFINITY} and order the richest players on the board
 * arbitrarily among themselves.
 *
 * <p>A player who does not hold the named resource is not a row on this board at all, and is dropped
 * before the ranking rather than given a blank cell: a blank cell would be a claim that this player has
 * no money, where the truth is that they are not a rich-money player and belong on a different board.
 */
@Slf4j
public class PlayerResourceLeaderboardDataProvider implements LeaderboardDataProvider {

    public static final String KEY = "player_resource";

    /**
     * Field holding the player's own id, as a UUID string.
     *
     * <p>Not {@code _id}: that is Mongo's own object id, a different thing entirely, and one that names
     * no player.
     */
    private static final String PLAYER_ID_KEY = "id";

    /**
     * Root of the player document's {@code inventory}, which holds the section array this provider
     * reads.
     */
    private static final String INVENTORY_ROOT = "inventory";

    /**
     * Map of section name to that section's items, inside {@link #INVENTORY_ROOT}.
     */
    private static final String ITEMS_ROOT = "items";

    private static final String PATH_SEPARATOR = ".";

    /**
     * The dotted path of the one section every resource is stored in.
     *
     * <p>Built from {@link SimulatorPlayerInventory#OTHER} rather than written as {@code "other"} so it
     * cannot drift from the routing that puts the resources there in the first place — the constant is
     * a compile-time constant, so this names no class at runtime.
     */
    private static final String SECTION_PATH =
            INVENTORY_ROOT + PATH_SEPARATOR + ITEMS_ROOT + PATH_SEPARATOR + SimulatorPlayerInventory.OTHER;

    /**
     * Field of a {@code GameObjectDocument} holding the game's name for the object, which is what a
     * column's {@link LeaderboardColumnDefinition#getResource()} is matched against.
     */
    private static final String NAME_FIELD = "name";

    /**
     * Field of a resource element holding its {@link BigNumber} value.
     */
    private static final String VALUE_FIELD = "value";

    private final IPlayerDataService playerDataService;

    public PlayerResourceLeaderboardDataProvider(IPlayerDataService playerDataService) {
        this.playerDataService = playerDataService;
    }

    @Override
    public String getKey() {
        return KEY;
    }

    /**
     * Rejects a resource column that names no resource.
     *
     * <p>Validated here rather than with bean-validation annotations because
     * {@link LeaderboardColumnDefinition} is shared with providers whose columns have no resource — a
     * display name column must not be forced to declare one.
     *
     * <p>Nothing downstream could stand in for the check. An absent name matches no element of the
     * section, so every document reads as "this player does not hold it" and the board comes out empty;
     * a blank name is what an empty config value deserialises to and behaves identically. An empty board
     * reads as "nobody has that resource yet", which is a data problem and gets investigated as one
     * rather than as the missing config line that caused it.
     */
    @Override
    public void validate(LeaderboardColumnDefinition column, LeaderboardColumnDefinition rankColumn) {
        String resource = column.getResource();
        if (resource == null || resource.isBlank()) {
            throw new IllegalArgumentException(
                    "Player resource leaderboard column must declare a resource name. resource=%s".formatted(resource));
        }
    }

    /**
     * Reads every document that holds any inventory item and ranks the players who also hold the
     * ranking column's resource.
     *
     * <p>One query, for the reason every other ranking provider issues one: each of this provider's
     * columns reads a resource out of the document the ranking pass already fetched, and a second fetch
     * of the same player could answer with a different snapshot of their inventory.
     *
     * <p>The query filters on the section existing rather than on the resource, because the resource is
     * inside an array element and there is no query shape that filters on it. Players who hold items
     * but not this resource are read and then dropped by {@link #resourceValueOf}, which is the same
     * outcome as the missing-field filter the other providers use, reached a step later.
     *
     * <p>No sort and no limit on the query, and neither is an oversight — see the class comment. The
     * cost of ranking here is the price of not having an addressable path.
     */
    @Override
    public CompletableFuture<List<LeaderboardEntry>> loadEntries(Leaderboard leaderboard) {
        List<LeaderboardColumnDefinition> columns = getSupportedColumns(leaderboard);
        LeaderboardColumnDefinition rankColumn = requireRankColumn(leaderboard, columns);
        String rankResource = rankColumn.getResource();
        String boardKey = leaderboard.getBoard().getKey();
        INoSQLDatabase database = playerDataService.getDatabase();

        IDocument query = database.createDocument().exists(SECTION_PATH, true);

        return database.find(playerDataService.getCollectionName(), query)
                .thenApply(rows -> {
                    List<PlayerDocumentValues.RankedRow> ranked = new ArrayList<>(rows.size());
                    for (IDocument row : rows) {
                        UUID playerId = playerIdOf(row);
                        if (playerId == null) {
                            log.debug("Dropped leaderboard row with an unrecoverable player id. boardKey={}, resource={}",
                                    boardKey, rankResource);
                            continue;
                        }
                        BigNumber value = resourceValueOf(row, rankResource);
                        if (value == null) {
                            log.debug("Dropped leaderboard row without the ranked resource. boardKey={}, resource={}",
                                    boardKey, rankResource);
                            continue;
                        }
                        ranked.add(new PlayerDocumentValues.RankedRow(playerId, value, formatCells(columns, row)));
                    }
                    // The sort, the truncation and the numbering are PlayerDocumentValues', not a second
                    // copy of them: a BigNumber comparison rule written twice is two opportunities for
                    // the copy to be the one that is wrong, and the two boards cannot then be checked
                    // against each other.
                    return PlayerDocumentValues.rankByBigNumber(ranked, leaderboard.getEntriesLimit());
                });
    }

    /**
     * Fills this provider's columns for players already on the board.
     *
     * <p>{@link IPlayerDataService#requestCachedData(UUID)} is used rather than
     * {@code requestData(Player)} for two reasons. It takes a {@link UUID}, so the whole read needs no
     * Bukkit player — the refresh path only ever has ids — and it is synchronous, being a cache lookup
     * and a copy of the cached document, so there is nothing to wait for and completing inline keeps each
     * entry consistent with the id it was requested for.
     *
     * <p>The id comes from the argument, not from the document: the requested player is by definition
     * the player the cell belongs to, and reading the id back out of a cached document that has not been
     * re-saved since some earlier point would key the row to whoever it used to be.
     *
     * <p>A player with no cached document is absent from the result rather than blank, exactly as in the
     * ranking pass: this provider has no opinion about who belongs on the board, it renders the ones the
     * ranking column already established.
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
     * player, and neither may reach the rank map, where a null key poisons every later lookup and makes
     * {@code getPlayerRank} throw instead of answering -1.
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
     * The named resource's value out of the player's section, or {@code null} when they do not hold
     * it.
     *
     * <p>Scanned by {@link #NAME_FIELD} rather than indexed, which is the whole of this method: the
     * array holds whatever that player has collected in the order they collected it, so the resource
     * asked for can be at any position, and an implementation that read the first element, or the
     * element at the resource's own index on some other player, would answer with a different resource
     * for every player on the board.
     *
     * <p>The first element carrying the name wins. Two elements with the same name is malformed data
     * rather than a case to resolve, and taking the first keeps the answer a function of storage order
     * rather than of which of two contradictory values was read last.
     */
    private BigNumber resourceValueOf(IDocument document, String resource) {
        IDocument inventory = document.getDocument(INVENTORY_ROOT);
        if (inventory == null) {
            return null;
        }
        IDocument items = inventory.getDocument(ITEMS_ROOT);
        if (items == null) {
            return null;
        }
        // A list, read through the one accessor that can hand one back: IDocument has no list accessor
        // at all, so getDocument would answer null for an array and the column would be blank forever.
        List<?> section = items.get(SimulatorPlayerInventory.OTHER, List.class);
        if (section == null) {
            return null;
        }
        for (Object element : section) {
            IDocument item = PlayerDocumentValues.elementAsDocument(element, items);
            if (item == null || !resource.equals(item.getString(NAME_FIELD))) {
                continue;
            }
            return PlayerDocumentValues.bigNumberAt(item, VALUE_FIELD);
        }
        return null;
    }

    /**
     * Renders one cell per served column, in {@code columns} order.
     *
     * <p>The cell count equals the number of columns this provider serves, which is the assembler's
     * index contract: {@code LeaderboardColumnAssembler} puts the k-th served column at index k, so a
     * board declaring two resource columns with a provider answering one cell would render the second
     * blank with no error anywhere — and two columns naming different resources are the normal shape of
     * this board, not an exotic one.
     *
     * <p>A resource the player does not hold renders blank rather than being dropped here. Dropping is
     * the ranking pass's job, and this overload has been given the player set to render; the two
     * overloads therefore differ on purpose, because only the ranking pass is discovering the board.
     *
     * <p>Values reach the format as {@link BigNumber#toDouble()}, the same conversion
     * {@link PlayerLeaderboardDataProvider} makes for a {@code bigNumber} column, and for the same
     * reason: {@link dev.matswuuu.simulator.leaderboard.LeaderboardFormat} is {@code double}-based, so a
     * resource past roughly {@code 1.8e308} renders as {@link Double#POSITIVE_INFINITY}. Resources are
     * exactly the values that reach that far, so {@link dev.matswuuu.simulator.leaderboard.LeaderboardFormat#SHORT_NUMBER}
     * is what a money board wants; it keeps a human-scale rendering for as long as a double holds the
     * value at all. The ordering of the board is unaffected either way, because it is decided by the
     * {@link BigNumber} this pass compares and never by the rendered value.
     */
    private List<String> formatCells(List<LeaderboardColumnDefinition> columns, IDocument document) {
        List<String> cells = new ArrayList<>(columns.size());
        for (LeaderboardColumnDefinition column : columns) {
            BigNumber value = resourceValueOf(document, column.getResource());
            cells.add(value == null ? "" : column.getFormat().format(value.toDouble()));
        }
        return cells;
    }

    /**
     * Resolves the single column that orders the board.
     *
     * <p>{@code LeaderboardService} validates this when the leaderboard is loaded; repeating it here is a
     * cheap second line, because a wrong guess there silently ranks by the wrong resource rather than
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
