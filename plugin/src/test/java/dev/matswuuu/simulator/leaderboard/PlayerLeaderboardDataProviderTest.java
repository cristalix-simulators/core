package dev.matswuuu.simulator.leaderboard;

import dev.matswuuu.simulator.leaderboard.config.LeaderboardColumnDefinition;
import dev.matswuuu.simulator.leaderboard.provider.LeaderboardEntry;
import dev.matswuuu.simulator.leaderboard.provider.PlayerLeaderboardDataProvider;
import org.junit.jupiter.api.Test;
import ru.cristalix.core.database.FindOptions;
import ru.cristalix.core.database.document.IDocument;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins what {@link PlayerLeaderboardDataProvider} asks Mongo for, and how it turns the answer into
 * board rows.
 *
 * <p>This provider is the only one that talks to the database directly rather than through a Core
 * API service, and every one of its failure modes is silent: a wrong collection, an unfiltered
 * query or a dotted path that is not walked all produce a board that renders, in the expected shape,
 * with wrong or blank numbers on it. Nothing throws and nothing is logged. That is why so much of
 * what is asserted here is the <em>contents</em> of the query and the options rather than that a
 * call happened, and why {@link #walksNestedPathsBecauseAMongoDocumentDoesNotResolveDottedKeys()}
 * exists at all.
 *
 * <p>The documents are real {@code MongoDocument}s built the way the server builds them — nested
 * values through the same {@code put} that round-trips them through JSON — because the property under
 * test <em>is</em> that shape. A stub handing back a flat map with the key {@code "rebirthStore.rebirthPoints"}
 * in it would make every path question in this file answer the wrong way.
 */
class PlayerLeaderboardDataProviderTest {

    private static final UUID FIRST = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final UUID SECOND = UUID.fromString("00000000-0000-0000-0000-0000000000b0");
    private static final UUID THIRD = UUID.fromString("00000000-0000-0000-0000-0000000000c3");
    private static final UUID FOURTH = UUID.fromString("00000000-0000-0000-0000-0000000000d4");

    private static final String NESTED_PATH = "rebirthStore.rebirthPoints";
    private static final String SCALAR_PATH = "lastJoinTime";

    private static List<UUID> playerIdsOf(List<LeaderboardEntry> entries) {
        return entries.stream().map(LeaderboardEntry::playerId).toList();
    }

    private static List<Long> ranksOf(List<LeaderboardEntry> entries) {
        return entries.stream().map(LeaderboardEntry::rank).toList();
    }

    /**
     * The ranking pass is allowed to ask exactly one question, and it has to be the right one:
     * this provider's collection, filtered to the documents that have the ranking path, sorted
     * descending on that path, bounded by the board's entries limit.
     *
     * <p>All four are asserted, not just that a {@code find} happened, because each of them
     * independently yields a board that looks right and is not. The wrong collection ranks a copy
     * of the players and would only ever be noticed once the two drifted. A missing
     * {@code exists(path, true)} spends the whole entries limit on players who have never had the
     * value — Mongo sorts a missing field as null and orders nulls last, so they end up at the
     * bottom of a board sized for the players who have it. Sorting ascending puts the worst player
     * on top. An unbounded limit returns rows nobody asked for, and an unbounded <em>skip</em> is not
     * set at all: this pass is the top of the board, not a page of it.
     *
     * <p>Rows are returned in the order handed over, so the ranks here are also the assertion that
     * ranks are assigned from response position and not from anything a fake could claim.
     */
    @Test
    void ranksTheBoardWithOneFindOnThePlayersOwnCollection() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringFind(List.of(
                PlayerLeaderboardTestFixture.playerDocument(FIRST, "rebirthStore", Map.of("rebirthPoints", 1200)),
                PlayerLeaderboardTestFixture.playerDocument(SECOND, "rebirthStore", Map.of("rebirthPoints", 900)),
                PlayerLeaderboardTestFixture.playerDocument(THIRD, "rebirthStore", Map.of("rebirthPoints", 40))));
        var provider = new PlayerLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(PlayerLeaderboardTestFixture.playerDocumentColumn(NESTED_PATH, true)), 25);

        List<LeaderboardEntry> entries = provider.loadEntries(leaderboard).join();

        assertEquals(1, playerDataService.findCalls(),
                "every column this provider serves reads a path out of the documents the ranking query already "
                        + "returned, so a second query would answer with a possibly different snapshot of the "
                        + "same players");
        assertEquals(PlayerLeaderboardTestFixture.COLLECTION, playerDataService.lastCollection(),
                "the collection has to be the one the player data is saved to; any other collection ranks a copy "
                        + "of the players and drifts from them silently");
        IDocument query = playerDataService.lastQuery();
        assertEquals(Set.of(NESTED_PATH), query.keys(),
                "the ranking path may be the only filter: a second, unrelated filter would silently drop players "
                        + "who are legitimately on the board");
        assertEquals(Boolean.TRUE, query.getDocument(NESTED_PATH).getBoolean("$exists"),
                "players who have never had this value must not take a slot, and Mongo sorts a missing field as "
                        + "null, which is not a descending sort that skips them");
        FindOptions options = playerDataService.lastFindOptions();
        assertEquals(25, options.getLimit(),
                "the fetch must be bounded by the board's entries limit, or the response is a slice nobody asked for");
        assertNull(options.getSkip(),
                "this pass is the top of the board rather than a page of it: a skip would push the leaders off "
                        + "the board entirely");
        assertEquals(-1, options.getSort().get(NESTED_PATH, Number.class).intValue(),
                "the sort key must be the ranking path, descending — ascending puts the worst player on top, and "
                        + "a different key sorts a field the author did not ask about");
        assertEquals(List.of(FIRST, SECOND, THIRD), playerIdsOf(entries),
                "the response rows carry their player id, so the board's rows are named");
        assertEquals(List.of(1L, 2L, 3L), ranksOf(entries),
                "rank is the row's place on the board, so it runs 1..N over the rows that came back");
    }

    /**
     * A row whose id cannot be recovered is dropped, and the ranks of the rows that survived are
     * renumbered from one.
     *
     * <p>Three unusable shapes rather than one, because they fail differently: an {@code id} that is
     * present but unparseable, an {@code id} that is absent altogether, and — the case this test is
     * really about — a {@code THIRD} row in the middle so that a dropped row sits <em>between</em> two
     * survivors. A provider that ranked by its loop index and filtered afterwards reports 1, 3 and
     * has left place 2 belonging to a player that is not on the board; the board then shows a gap,
     * every rank below it is one too high, and {@code LeaderboardService} hands the client those
     * numbers as fact.
     *
     * <p>The survivors are asserted by id as well as by count, so a provider that dropped the wrong
     * row cannot pass.
     */
    @Test
    void dropsRowsWhosePlayerIdCannotBeRecoveredWithoutLeavingAHoleInTheRanks() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringFind(List.of(
                PlayerLeaderboardTestFixture.playerDocument(FIRST, "rebirthStore", Map.of("rebirthPoints", 1200)),
                LeaderboardTestFixture.document("id", "not-a-uuid", "rebirthStore", Map.of("rebirthPoints", 1000)),
                PlayerLeaderboardTestFixture.playerDocument(SECOND, "rebirthStore", Map.of("rebirthPoints", 900)),
                LeaderboardTestFixture.document("rebirthStore", Map.of("rebirthPoints", 500))));
        var provider = new PlayerLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(PlayerLeaderboardTestFixture.playerDocumentColumn(NESTED_PATH, true)));

        List<LeaderboardEntry> entries = provider.loadEntries(leaderboard).join();

        assertEquals(List.of(FIRST, SECOND), playerIdsOf(entries),
                "an unparseable id and a missing id must both be dropped: neither can be attributed to a player, "
                        + "and a null key in the rank map poisons every later lookup for that player");
        assertEquals(List.of(1L, 2L), ranksOf(entries),
                "the dropped row sits between the survivors, so ranking by pre-drop position would report 1 and 3 "
                        + "and leave place 2 owned by a player who is not on the board");
    }

    /**
     * The player id comes from the document's {@code id} field, never from {@code _id}.
     *
     * <p>Both fields are present on a document read back out of Mongo and they are different things:
     * {@code id} is {@code SimulatorPlayerDocument}'s own player id, and {@code _id} is Mongo's
     * object id, which is not a player's id at all and does not parse as one. The document here
     * carries a perfectly parsable {@code _id} belonging to a different player, so a provider reading
     * it would answer with a real-looking UUID — and would put somebody else's row on the board, with
     * no error anywhere, which is the failure mode that cannot be traced back later.
     */
    @Test
    void readsThePlayerIdFromIdAndNotFromTheMongoObjectId() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringFind(List.of(
                LeaderboardTestFixture.document(
                        "_id", THIRD.toString(),
                        "id", FIRST.toString(),
                        "rebirthStore", Map.of("rebirthPoints", 1200))));
        var provider = new PlayerLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(PlayerLeaderboardTestFixture.playerDocumentColumn(NESTED_PATH, true)));

        List<LeaderboardEntry> entries = provider.loadEntries(leaderboard).join();

        assertEquals(List.of(FIRST), playerIdsOf(entries),
                "_id is Mongo's object id and belongs to whoever wrote that document; the row must resolve to the "
                        + "player the player document is about, or the board shows another player entirely");
    }

    /**
     * A nested value is read by walking the path, because a {@code MongoDocument} does not resolve a
     * dotted key.
     *
     * <p>This is the empirical check the implementation rests on. {@code Document#get(String, Class)}
     * is a plain lookup in the top-level map — the whole of it is {@code data.get(key)} — so
     * {@code get("rebirthStore.rebirthPoints", Number.class)} answers {@code null} for a value that is
     * genuinely in the document, and a provider that read nested paths that way renders every nested
     * column blank without a single error. The first assertion below pins that, so this test fails
     * rather than going quietly stale if a future Core API release teaches {@code get} to walk paths;
     * the second pins the walk that works instead.
     *
     * <p>The scalar case is asserted alongside it because the two come apart in the worst way: a
     * document's top-level scalars keep working while every nested column goes blank, which looks
     * like a data problem rather than a read problem.
     */
    @Test
    void walksNestedPathsBecauseAMongoDocumentDoesNotResolveDottedKeys() {
        IDocument document = PlayerLeaderboardTestFixture.playerDocument(FIRST,
                "rebirthStore", Map.of("rebirth", 3, "rebirthPoints", 1200),
                "lastJoinTime", 1740000000000L);

        assertNull(document.get("rebirthStore.rebirthPoints", Number.class),
                "if this ever resolves, MongoDocument.get has learned to walk dotted keys and the explicit walk in "
                        + "the provider is no longer the only way to read a nested value — re-check whether it can be "
                        + "dropped for something simpler");
        assertEquals(1200, document.getDocument("rebirthStore").get("rebirthPoints", Number.class).intValue(),
                "the value is in the document and is readable one segment at a time, which is why a dotted get that "
                        + "answers null would be an empty cell rather than a missing row");
        assertEquals(1740000000000L, document.get(SCALAR_PATH, Number.class).longValue(),
                "a top-level scalar resolves through the same call, so the provider must not walk a single-segment "
                        + "path into a sub-document and lose it");
    }

    /**
     * A missing value, a non-numeric value and a map-valued value all render blank, and none of them
     * reaches {@link LeaderboardFormat}.
     *
     * <p>{@code LeaderboardFormat#format} takes a {@link Number}, and all three of its implementations
     * dereference it immediately, so a path onto a string or onto a sub-document would throw from
     * inside the board assembly — taking every other row of the board down, not just its own. A
     * {@code player_document} column can legitimately be pointed at anything the author wrote, so
     * that check is the provider's job, not the format's.
     *
     * <p>The map case is the interesting one: {@code statistics} is a
     * {@code Map<String, BigNumber>} and {@code purchasedDonate} a {@code Map<String, Integer>}, so
     * reading either as a number has to be a null and not a cast failure, however many segments deep
     * it is walked. The final assertion is the mechanism — it is what the blank cell protects against,
     * and it is written down so that a future {@code format} which tolerates null does not leave this
     * test protecting nothing.
     */
    @Test
    void rendersMissingNonNumericAndMapValuedPathsAsBlankCells() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringFind(List.of(
                PlayerLeaderboardTestFixture.playerDocument(FIRST,
                        "rebirthStore", Map.of("rebirth", 3),
                        "purchasedDonate", Map.of("premium", 4),
                        "statistics", Map.of("kills", Map.of("mantissa", 5.0, "exponent", 2.0)))));
        var provider = new PlayerLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(List.of(
                PlayerLeaderboardTestFixture.playerDocumentColumn(NESTED_PATH, true),
                PlayerLeaderboardTestFixture.playerDocumentColumn("rebirthStore.rebirth", false),
                PlayerLeaderboardTestFixture.playerDocumentColumn("purchasedDonate", false),
                PlayerLeaderboardTestFixture.playerDocumentColumn("statistics", false)));

        List<LeaderboardEntry> entries = provider.loadEntries(leaderboard).join();

        assertEquals(List.of("", "3", "", ""), entries.get(0).cells(),
                "the absent nested leaf, the present numeric leaf, the map-valued leaf and the statistics map must "
                        + "render blank, the value, blank and blank — a map is not a number at any depth, and a "
                        + "String is not one either, so neither may be handed to a Number-only format");
        assertEquals(List.of("3"), entries.get(0).cells().stream().filter(cell -> !cell.isEmpty()).toList(),
                "exactly one of these four columns has a number to show, which is what makes the first assertion "
                        + "about the walk and not about the format accepting blanks");
        assertThrows(NullPointerException.class, () -> LeaderboardFormat.SHORT_NUMBER.format(null),
                "formatting an absent value is what used to happen here, and NumberUtils dereferences it; if this "
                        + "ever stops throwing, the blank-cell check is no longer protecting anything");
    }

    /**
     * The targeted overload reads each requested id's cached document, keys the result by that id, and
     * never touches the database.
     *
     * <p>{@code requestCachedData(UUID)} is the read, and it is synchronous — a cache lookup and a copy
     * of the cached document — so the future is already complete. {@code requestData(Player)} is the
     * read that would have needed a Bukkit player and a round trip, and this overload is reached with
     * nothing but ids: the refresh path has ids for every player on the board, and the join path has
     * exactly one. Both count is asserted, so a provider that reached for the Player overload — which
     * it cannot do here without Bukkit, but could do on a server — is caught rather than shipped.
     *
     * <p>The cached copy is a snapshot of whatever was last written, so it is not the thing that
     * decides whose row this is: the id that was asked for is. Both ways of getting that wrong are
     * covered — a copy with no {@code id} at all, which a provider reading it back would drop, and a
     * copy whose {@code id} names somebody else, which a provider reading it back would file under
     * the wrong player with that player's cells.
     */
    @Test
    void keysTheTargetedResultByTheIdItWasGivenAndNeverReadsTheDatabase() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringCached(Map.of(
                // No id field at all: a cache entry that has not been through a save with one yet.
                SECOND, LeaderboardTestFixture.document("rebirthStore", Map.of("rebirthPoints", 900)),
                // An id naming a different player: the cached copy is a snapshot of whatever was last
                // written, and it is not the thing that decides whose row this is.
                THIRD, PlayerLeaderboardTestFixture.playerDocument(FIRST, "rebirthStore", Map.of("rebirthPoints", 40))));
        var provider = new PlayerLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(PlayerLeaderboardTestFixture.playerDocumentColumn(NESTED_PATH, true)), 10,
                Map.of(SECOND, 4L, THIRD, 7L));

        Map<UUID, LeaderboardEntry> entries =
                provider.loadEntries(leaderboard, List.of(FIRST, SECOND, THIRD)).join();

        assertEquals(0, playerDataService.findCalls(),
                "the targeted overload is given the players already on the board; re-ranking to rediscover them costs "
                        + "a top-rows query per self request and can only answer the wrong set");
        assertEquals(0, playerDataService.requestDataCalls(),
                "a refresh holds ids, never a Bukkit player, and the Player-typed read is a per-player fetch this "
                        + "overload has no reason to make");
        assertEquals(List.of(FIRST, SECOND, THIRD), playerDataService.cachedDataRequests(),
                "every requested player needs its own cached read, in the order they were given");
        assertEquals(List.of(SECOND, THIRD), List.copyOf(entries.keySet()),
                "FIRST has no cached document at all, and the caller renders a blank cell for it rather than the row "
                        + "failing; SECOND's copy carries no id and THIRD's carries somebody else's, so a provider "
                        + "that read the id back out of the document would drop one row and move the other to the wrong "
                        + "player");
        assertEquals(SECOND, entries.get(SECOND).playerId(),
                "the id comes from the argument the caller asked about, not from whatever the cached copy holds");
        assertEquals(4L, entries.get(SECOND).rank(),
                "a ranked player's place must be copied from the leaderboard, not rediscovered here");
        assertEquals(7L, entries.get(THIRD).rank(),
                "each entry carries the rank the leaderboard recorded for the id that was requested, so a row cannot "
                        + "inherit the place of whoever its cached copy used to belong to");
        assertEquals(List.of("900"), entries.get(SECOND).cells(),
                "the cached player document renders through the column's own path, walked the same way as in the "
                        + "ranking pass");
        assertEquals(List.of("40"), entries.get(THIRD).cells(),
                "THIRD's own value has to reach THIRD's row: the numbers in a cached copy are only the right numbers "
                        + "if they are attached to the player they were asked about");
    }

    /**
     * The targeted overload keeps the requested order and reports {@code -1} for a player the
     * leaderboard does not rank.
     *
     * <p>Both halves are independent of the ranks themselves: an implementation that put the entries
     * into an unordered map would report every rank correctly and still be wrong, because the
     * assembler zips these rows onto ids positionally. And {@code -1} is what the client reads as "no
     * place" — a provider that answered {@code 0} or invented a place would put unranked players on
     * the board with a position.
     */
    @Test
    void keepsTheRequestedIdOrderAndReportsNoPlaceForAnUnrankedPlayer() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringCached(Map.of(
                FIRST, PlayerLeaderboardTestFixture.playerDocument(FIRST, "rebirthStore", Map.of("rebirthPoints", 1200)),
                SECOND, PlayerLeaderboardTestFixture.playerDocument(SECOND, "rebirthStore", Map.of("rebirthPoints", 900))));
        var provider = new PlayerLeaderboardDataProvider(playerDataService);
        // Only SECOND is ranked, and the request deliberately asks for it second.
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(PlayerLeaderboardTestFixture.playerDocumentColumn(NESTED_PATH, true)), 10, Map.of(SECOND, 1L));

        Map<UUID, LeaderboardEntry> entries =
                provider.loadEntries(leaderboard, List.of(SECOND, FIRST)).join();

        assertEquals(List.of(SECOND, FIRST), List.copyOf(entries.keySet()),
                "the result must stay in the order the ids were requested, whatever order the ranks were written in");
        assertEquals(-1L, entries.get(FIRST).rank(),
                "a player the leaderboard does not rank must read as -1, never 0: the client reads that as \"no place\"");
    }

    /**
     * A board may declare several {@code player_document} columns, and every one of them gets a cell.
     *
     * <p>This is a bug class this subsystem has already been bitten by once:
     * {@code PlayerDisplayNameLeaderboardDataProvider} emitted one cell regardless of how many
     * display name columns the board declared, which the assembler cannot detect — it places the k-th
     * served column at index k, so an entry carrying fewer cells than that silently renders every
     * column past the missing one blank, and Wada serialises rows flat with no per-row column count to
     * complain about. The two columns here read different paths, so a provider that filled the cells
     * from one path regardless of the column would be caught too.
     */
    @Test
    void fillsOneCellPerPlayerDocumentColumnOnABoard() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringFind(List.of(
                PlayerLeaderboardTestFixture.playerDocument(FIRST,
                        "rebirthStore", Map.of("rebirth", 3, "rebirthPoints", 1200),
                        "lastJoinTime", 1740000000000L)));
        var provider = new PlayerLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(List.of(
                PlayerLeaderboardTestFixture.playerDocumentColumn(NESTED_PATH, true),
                PlayerLeaderboardTestFixture.playerDocumentColumn("rebirthStore.rebirth", false),
                PlayerLeaderboardTestFixture.playerDocumentColumn(SCALAR_PATH, false)));

        List<LeaderboardEntry> entries = provider.loadEntries(leaderboard).join();

        assertEquals(List.of("1200", "3", "1740000000000"), entries.get(0).cells(),
                "three served columns must produce three cells read from three different paths, each formatted by its "
                        + "own column — one cell, or one path reused for all of them, blanks or misreports the rest");
    }

    /**
     * A column with no usable path is rejected at build time, and so is a path into {@code statistics}.
     *
     * <p>A missing path has two ways of failing quietly. The ranking pass would sort on a null key,
     * which matches nothing and returns an empty board that reads as "nobody has played yet" — which
     * looks like a data problem and gets investigated as one. A non-ranking column would read nothing
     * and render blank forever. Both are configuration mistakes that should name themselves.
     *
     * <p>The {@code statistics} rejection is the substantive one. {@code statistics} is a
     * {@code Map<String, BigNumber>} and a {@code BigNumber} serialises to a {@code {mantissa,
     * exponent}} object, so a single sort key compares whole objects and a compound key on the two halves
     * cannot be relied on to arrive in the right order — it does not, for half of all paths. Either way
     * it does not throw, nothing logs it, and the board comes out ordered by something other than the
     * number while displaying real-looking values. Declaring {@code bigNumber} on the column would rank
     * them correctly, so the message sends the author to the statistics provider instead of leaving them
     * to find out from the board.
     */
    @Test
    void rejectsAPathlessColumnAndAStatisticsPathAtBuildTime() {
        var provider = new PlayerLeaderboardDataProvider(PlayerLeaderboardTestFixture.answeringFind(List.of()));
        var rankColumn = PlayerLeaderboardTestFixture.playerDocumentColumn(NESTED_PATH, true);

        IllegalArgumentException missing = assertThrows(IllegalArgumentException.class,
                () -> provider.validate(PlayerLeaderboardTestFixture.playerDocumentColumn(null, false), rankColumn),
                "a column with no path cannot be read and cannot be sorted on, and the two failures look like "
                        + "something else entirely: an empty board or a permanently blank cell");
        assertTrue(missing.getMessage().contains("path"),
                "the message has to name what is missing, or the author is left guessing between path, criterion and "
                        + "period: " + missing.getMessage());
        assertTrue(missing.getMessage().contains("null"),
                "the message has to carry the value it rejected, so a generated or defaulted path is recognisable: "
                        + missing.getMessage());

        IllegalArgumentException blank = assertThrows(IllegalArgumentException.class,
                () -> provider.validate(PlayerLeaderboardTestFixture.playerDocumentColumn("  ", false), rankColumn),
                "a blank path is not a path: it is what an empty config value deserialises to, and sorting on it "
                        + "matches nothing while reading it yields null");
        assertTrue(blank.getMessage().contains("path"),
                "the blank-path rejection has to name the field too: " + blank.getMessage());

        IllegalArgumentException statistics = assertThrows(IllegalArgumentException.class,
                () -> provider.validate(PlayerLeaderboardTestFixture.playerDocumentColumn("statistics.kills", true), rankColumn),
                "BigNumber values cannot be ordered by one sort key, so a statistics path would silently rank by "
                        + "mantissa's leading digit rather than fail");
        IllegalArgumentException statisticsRoot = assertThrows(IllegalArgumentException.class,
                () -> provider.validate(PlayerLeaderboardTestFixture.playerDocumentColumn("statistics", true), rankColumn),
                "the bare statistics map is the same mistake with no leaf: it is a map of BigNumber objects, so it "
                        + "orders by nothing at all");
        assertTrue(statistics.getMessage().contains("player_statistics"),
                "the rejection has to name the provider that does support statistics, or the author has no route "
                        + "from \"rejected\" to a working config: " + statistics.getMessage());
        assertTrue(statistics.getMessage().contains("statistics.kills"),
                "the rejected path has to be echoed back, so one bad column is identifiable in a board with several: "
                        + statistics.getMessage());
        assertTrue(statisticsRoot.getMessage().contains("statistics"),
                "the bare-map rejection names what it refused for the same reason: " + statisticsRoot.getMessage());
    }

    /**
     * A period on a {@code player_document} column changes nothing, and a board may mix period-bearing
     * and period-less columns.
     *
     * <p>{@code period} is the third field the {@link LeaderboardColumnDefinition} contract lists as
     * provider-conditional, and {@code PlayerStatisticsLeaderboardDataProvider} cross-checks every
     * column's period against the ranking column's. A player document has no period axis at all — the
     * field is a statistic-document concept — so this provider neither reads it nor requires it, and
     * a column that has inherited one must not be rejected for having it. Cross-checking it here would
     * reject every such column against the ranking column's own, or against itself.
     *
     * <p>Asserted as a comparison rather than a single outcome: the same rows through a board whose
     * column declares a period and a board whose column does not must produce identical ranks and
     * cells, which is what "ignored" has to mean if it is to mean anything. A provider that read the
     * period to pick a data source would pass a single-assertion version of this test.
     */
    @Test
    void ignoresAPeriodOnAPlayerDocumentColumn() {
        List<IDocument> rows = List.of(
                PlayerLeaderboardTestFixture.playerDocument(FIRST, "rebirthStore", Map.of("rebirthPoints", 1200)),
                PlayerLeaderboardTestFixture.playerDocument(SECOND, "rebirthStore", Map.of("rebirthPoints", 900)));
        var periodlessColumn = PlayerLeaderboardTestFixture.playerDocumentColumn(NESTED_PATH, true);
        var periodColumn = PlayerLeaderboardTestFixture.playerDocumentColumn(NESTED_PATH, true);
        periodColumn.setPeriod(LeaderboardTestFixture.PERIOD);

        List<LeaderboardEntry> periodless = new PlayerLeaderboardDataProvider(
                PlayerLeaderboardTestFixture.answeringFind(rows))
                .loadEntries(LeaderboardTestFixture.leaderboard(List.of(periodlessColumn))).join();
        List<LeaderboardEntry> withPeriod = new PlayerLeaderboardDataProvider(
                PlayerLeaderboardTestFixture.answeringFind(rows))
                .loadEntries(LeaderboardTestFixture.leaderboard(List.of(periodColumn))).join();

        assertEquals(ranksOf(periodless), ranksOf(withPeriod),
                "a period on the column must not change the board's ranks: there is no per-period document to read, so "
                        + "any difference here would mean the period was used as a filter");
        assertEquals(periodless.get(0).cells(), withPeriod.get(0).cells(),
                "the rendered values must be identical too, for the same reason — and a provider that cross-checked "
                        + "periods would have thrown instead of answering at all");
        assertEquals(List.of(FIRST, SECOND), playerIdsOf(withPeriod),
                "both boards describe the same two rows, which is what makes the two comparisons above about the "
                        + "period and not about the data");
    }

    /**
     * A plain path is accepted.
     *
     * <p>The counterpart to {@link #rejectsAPathlessColumnAndAStatisticsPathAtBuildTime()}: a validation
     * hook that rejected everything would pass that test on its own and still break every working
     * board. Nothing is asserted here because nothing is returned — reaching the end of the method
     * <em>is</em> the expectation, and an assertion would have to be about the provider rather than
     * about its answer.
     */
    @Test
    void acceptsAPlainPath() {
        var provider = new PlayerLeaderboardDataProvider(PlayerLeaderboardTestFixture.answeringFind(List.of()));
        var rankColumn = PlayerLeaderboardTestFixture.playerDocumentColumn(NESTED_PATH, true);

        provider.validate(rankColumn, rankColumn);
        provider.validate(PlayerLeaderboardTestFixture.playerDocumentColumn(SCALAR_PATH, false), rankColumn);
    }

}