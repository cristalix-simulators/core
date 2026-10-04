package dev.matswuuu.simulator.leaderboard;

import dev.matswuuu.simulator.leaderboard.provider.LeaderboardEntry;
import dev.matswuuu.simulator.leaderboard.provider.PlayerResourceLeaderboardDataProvider;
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
 * Pins how {@link PlayerResourceLeaderboardDataProvider} finds a resource in a player's inventory and
 * ranks the players by it.
 *
 * <p>This provider is the only one that ranks in Java rather than in the database, and every way it can
 * get that wrong produces a board that renders in the expected shape:
 *
 * <ul>
 *   <li>Reading the resource positionally answers with a <em>different resource</em> for a different
 *       player, because an element is appended only the first time that player obtains it
 *       ({@code SimulatorPlayer#addResource} merges afterwards), so the index of "money" is whatever order
 *       that one player first collected things in. No assertion of shape can see this — only the value.
 *   <li>Truncating before ranking spends the whole entries limit on whichever documents the database
 *       answered first, and the actual leaders are never read.
 *   <li>Sorting by the rendered value instead of the {@code BigNumber} ties the board's order to the
 *       column's formatting, and rounds away the difference between {@code 9E17} and {@code 1E18}.
 * </ul>
 *
 * <p>So the fixtures here are deliberately adversarial about storage order, every rank and cell is
 * asserted by value, and the query is pinned as tightly as the ranking: this provider sets no sort and no
 * limit, and a test that only asserted "a find happened" would pass for an implementation that got both
 * wrong.
 */
class PlayerResourceLeaderboardDataProviderTest {

    private static final UUID FIRST = UUID.fromString("00000000-0000-0000-0000-0000000000e1");
    private static final UUID SECOND = UUID.fromString("00000000-0000-0000-0000-0000000000e2");
    private static final UUID THIRD = UUID.fromString("00000000-0000-0000-0000-0000000000e3");
    private static final UUID FOURTH = UUID.fromString("00000000-0000-0000-0000-0000000000e4");
    private static final UUID FIFTH = UUID.fromString("00000000-0000-0000-0000-0000000000e5");

    private static final String MONEY = "money";
    private static final String GEM = "gem";

    /**
     * The one array every resource is stored in, as it is in the collection: {@code inventory.items.other}.
     * Written out rather than derived, because the point of several tests below is that the stored shape is
     * this and not anything a provider could guess.
     */
    private static final String SECTION_PATH = "inventory.items.other";

    private static List<UUID> playerIdsOf(List<LeaderboardEntry> entries) {
        return entries.stream().map(LeaderboardEntry::playerId).toList();
    }

    private static List<Long> ranksOf(List<LeaderboardEntry> entries) {
        return entries.stream().map(LeaderboardEntry::rank).toList();
    }

    /**
     * A player's money, whatever index the player happens to store it at.
     *
     * <p>The fixture puts {@code gem} first for every player and money at a <em>different</em> index per
     * player, which is the property real storage has and a naive fixture does not: {@code addResource}
     * appends only when the player does not already hold that resource, so the array is that player's
     * collection order and nothing else. A provider reading {@code inventory.items.other.0.value} answers
     * with {@code gem}'s value here — a number, formatted the same way, on the right row.
     */
    private static IDocument moneyAtAnyIndex(UUID playerId, double mantissa, long exponent) {
        return PlayerLeaderboardTestFixture.playerDocumentWithResources(playerId, List.of(
                PlayerLeaderboardTestFixture.resourceElement(GEM, 1, 2),
                PlayerLeaderboardTestFixture.resourceElement("xp", 5, 5),
                PlayerLeaderboardTestFixture.resourceElement(MONEY, mantissa, exponent)));
    }

    /**
     * The query asks the players' own collection for the documents that hold the section at all, and sets
     * neither a sort nor a limit.
     *
     * <p>The absence of both is the assertion this test exists for, and both absences are load-bearing.
     * A sort cannot be expressed at all: the resource is an element of an array, and Mongo has no sort key
     * meaning "the element of this array whose name is money" — the nearest thing, a positional key like
     * {@code inventory.items.other.0.value}, names a different resource for a different player and would
     * order the board by whatever each player happened to collect first. And a limit is the other half of
     * the same trap: truncating before ranking correctly spends the whole entries limit on whichever
     * documents the database answered first, so the actual leaders are never read at all. Truncation
     * happens after the sort, where it means what it says.
     *
     * <p>The filter is on the section rather than on the resource, which is not a compromise the provider
     * chose: there is no query shape that filters on an array element by name. Players who hold items but
     * not this resource are read and dropped a step later, which is the same outcome as the
     * missing-field filter the other ranking providers use.
     */
    @Test
    void queriesForTheSectionAndSetsNeitherSortNorLimit() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringFind(List.of(moneyAtAnyIndex(FIRST, 1, 3)));
        var provider = new PlayerResourceLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(PlayerLeaderboardTestFixture.resourceColumn(MONEY, true)), 5);

        provider.loadEntries(leaderboard).join();

        assertEquals(1, playerDataService.findCalls(),
                "every column this provider serves reads a resource out of the documents the ranking query already "
                        + "returned, and a second fetch of the same player could answer with a different snapshot "
                        + "of their inventory");
        assertEquals(PlayerLeaderboardTestFixture.COLLECTION, playerDataService.lastCollection(),
                "the collection has to be the one the player data is saved to; any other collection ranks a copy "
                        + "of the players and drifts from them silently");
        IDocument query = playerDataService.lastQuery();
        assertEquals(Set.of(SECTION_PATH), query.keys(),
                "the section is the only thing that can be filtered on: a filter naming a resource would have to "
                        + "address an array element by index, which is a different resource for a different player");
        assertEquals(Boolean.TRUE, query.getDocument(SECTION_PATH).getBoolean("$exists"),
                "players holding no item at all cannot be on a resource board, and reading them costs a scan of the "
                        + "collection for rows that can only be dropped");

        FindOptions options = playerDataService.lastFindOptions();
        assertNull(options,
                "the two-argument find is what this provider must use: the options overload would have to carry a "
                        + "sort it cannot express and a limit it cannot apply yet, and an empty options document "
                        + "would be a claim that neither was needed rather than that they do not exist — a sort "
                        + "key here would name a positional array element, and a limit here would truncate the "
                        + "leaders away before anything is ranked");
    }

    /**
     * The named resource is read out of the array by name, whatever index the player stored it at.
     *
     * <p>This is the assertion the whole provider exists for, and it is why the fixtures put money at three
     * different positions across the three players. A provider that read the first element, or the element at
     * some fixed index, answers with {@code gem} — a real number, formatted identically, on the right row —
     * and no shape assertion can tell it apart. The values here are deliberately far apart so a positional
     * read cannot coincide with the right answer for even one of them.
     */
    @Test
    void findsTheNamedResourceWhicheverIndexThePlayerStoredItAt() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringFind(List.of(
                // Money last, behind two other resources.
                moneyAtAnyIndex(FIRST, 1, 18),
                // Money first: the only player for whom a positional read would be right by accident.
                PlayerLeaderboardTestFixture.playerDocumentWithResources(SECOND, List.of(
                        PlayerLeaderboardTestFixture.resourceElement(MONEY, 2, 2),
                        PlayerLeaderboardTestFixture.resourceElement(GEM, 9, 9))),
                // Money in the middle of four.
                PlayerLeaderboardTestFixture.playerDocumentWithResources(THIRD, List.of(
                        PlayerLeaderboardTestFixture.resourceElement("stone", 7, 7),
                        PlayerLeaderboardTestFixture.resourceElement(MONEY, 3, 0),
                        PlayerLeaderboardTestFixture.resourceElement(GEM, 1, 1),
                        PlayerLeaderboardTestFixture.resourceElement("luck", 4, 4)))));
        var provider = new PlayerResourceLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(PlayerLeaderboardTestFixture.resourceColumn(MONEY, true)));

        List<LeaderboardEntry> entries = provider.loadEntries(leaderboard).join();

        assertEquals(List.of("1000000000000000000", "200", "3"), entries.stream()
                .map(entry -> entry.cells().get(0)).toList(),
                "each row has to show the money its own player holds: a positional read would answer with gem or "
                        + "stone, which is a differently-valued number on the right row and reads as a correct "
                        + "board — and it would only be right for SECOND, whose money happens to sit first");
    }

    /**
     * Two columns naming two different resources on one board both fill, from the same fetch.
     *
     * <p>The cell count is the contract the assembler depends on, and it is the one this provider could
     * plausibly break: a provider that rendered the ranking column's resource for every cell would produce
     * a row of the right length showing one resource twice, and nothing on the server can see it — Wada
     * serialises rows flat and carries no per-row column count. {@code gem} sits at a different index from
     * {@code money} in every fixture, so filling both columns from one resource would also be wrong by value
     * rather than only by repetition.
     */
    @Test
    void fillsOneCellPerResourceColumnFromTheSameDocument() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringFind(List.of(
                PlayerLeaderboardTestFixture.playerDocumentWithResources(FIRST, List.of(
                        PlayerLeaderboardTestFixture.resourceElement(GEM, 1, 2),
                        PlayerLeaderboardTestFixture.resourceElement(MONEY, 1, 18)))));
        var provider = new PlayerResourceLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(List.of(
                PlayerLeaderboardTestFixture.resourceColumn(MONEY, true),
                PlayerLeaderboardTestFixture.resourceColumn(GEM, false)));

        List<LeaderboardEntry> entries = provider.loadEntries(leaderboard).join();

        assertEquals(2, entries.get(0).cells().size(),
                "two served columns must produce two cells: an entry with fewer renders every column past the "
                        + "missing one blank, and no server-side check reports it");
        assertEquals(List.of("1000000000000000000", "100"), entries.get(0).cells(),
                "each column reads its own resource out of its own position: gem is 1E2 and money is 1E18, so "
                        + "filling both cells from one resource would show 1000000000000000000 twice and pass a "
                        + "cell-count assertion");
    }

    /**
     * Rows are ordered by the ranking resource's value, descending, and the order is decided by the
     * {@code BigNumber} rather than by anything the column renders.
     *
     * <p>Three of the four values are chosen so that the two plausible wrong orders disagree with the
     * right one. {@code 9E17} and {@code 1E18} have the same magnitude to a {@code double}'s resolution but
     * are different numbers, and a provider sorting the rendered text or converting to a number with less
     * range puts {@code 9E17} first because its mantissa is larger. {@code 1E17} and {@code 9E16} have the
     * same length as strings and differ only in magnitude, which is what a lexicographic sort gets wrong.
     *
     * <p>The values are also handed over in a deliberate non-ranking order, because a sort that leaves the
     * response order alone would otherwise pass.
     */
    @Test
    void ranksDescendingByTheRankingResourcesValue() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringFind(List.of(
                // Deliberately not in rank order, and with the two hardest comparisons in the middle.
                moneyAtAnyIndex(FIRST, 1, 17),
                moneyAtAnyIndex(SECOND, 9, 16),
                moneyAtAnyIndex(THIRD, 9, 17),
                moneyAtAnyIndex(FOURTH, 1, 18)));
        var provider = new PlayerResourceLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(PlayerLeaderboardTestFixture.resourceColumn(MONEY, true)));

        List<LeaderboardEntry> entries = provider.loadEntries(leaderboard).join();

        assertEquals(List.of(FOURTH, THIRD, FIRST, SECOND), playerIdsOf(entries),
                "1E18 beats 9E17 beats 1E17 beats 9E16: the exponent decides the magnitude and the mantissa only "
                        + "orders within one, so a sort by mantissa — or by the rendered text, which puts 9E17 "
                        + "ahead of 1E18 because it is a longer string — produces a different board");
        assertEquals(List.of(1L, 2L, 3L, 4L), ranksOf(entries),
                "rank is the row's place on the board, so it runs 1..N over the rows that came back");
        assertEquals(List.of("1000000000000000000", "900000000000000000", "100000000000000000", "90000000000000000"),
                entries.stream().map(entry -> entry.cells().get(0)).toList(),
                "each row renders its own value, so a board sorted correctly but rendered from the wrong row's "
                        + "document would be caught here");
    }

    /**
     * A player who does not hold the named resource is not a row, ranks stay contiguous, and the entries
     * limit is applied after the ranking.
     *
     * <p>All three of these are about the same line: what happens between reading the documents and
     * numbering the rows. A player without the resource is dropped rather than given a blank cell, because
     * a blank cell claims this player has no money where the truth is that they are not a rich-money player
     * and belong on a different board; and the surviving rows are numbered afterwards, so a dropped or
     * truncated row never leaves a hole in the ranks.
     *
     * <p>The limit is the load-bearing half. It is applied after the sort, and the fixture is built so
     * that the biggest value is <em>last</em> in the order the documents were handed over — so an
     * implementation that truncated the response first, which is the only place a limit can be applied
     * without ranking in Java, would spend it on the two poorest players and put the actual leader on no
     * rank at all. Nothing else in the suite can see that, because nothing else sets a limit below the
     * number of players.
     */
    @Test
    void dropsPlayersWithoutTheResourceAndTruncatesOnlyAfterRanking() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringFind(List.of(
                // Two players hold money, and hold the least of it.
                moneyAtAnyIndex(FIRST, 1, 2),
                moneyAtAnyIndex(SECOND, 2, 2),
                // One holds items but not this resource: read and dropped.
                PlayerLeaderboardTestFixture.playerDocumentWithResources(THIRD, List.of(
                        PlayerLeaderboardTestFixture.resourceElement(GEM, 9, 9),
                        PlayerLeaderboardTestFixture.resourceElement("xp", 8, 8))),
                // One has no section at all: dropped the same way, a step earlier.
                PlayerLeaderboardTestFixture.playerDocument(FOURTH, "rebirthStore", Map.of("rebirthPoints", 9000)),
                // And the leader, last in storage order.
                moneyAtAnyIndex(FIFTH, 1, 30)));
        var provider = new PlayerResourceLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(PlayerLeaderboardTestFixture.resourceColumn(MONEY, true)), 2);

        List<LeaderboardEntry> entries = provider.loadEntries(leaderboard).join();

        assertEquals(List.of(FIFTH, SECOND), playerIdsOf(entries),
                "the leader is last in storage order and must still be first on the board, and the player holding "
                        + "other resources but no money is no row at all rather than a row with a blank cell");
        assertEquals(List.of(1L, 2L), ranksOf(entries),
                "two rows on a board limited to two, numbered 1 and 2: a dropped or truncated row must not leave "
                        + "a hole, because the board renders the rank and not the value");
    }

    /**
     * An unrecoverable player id is dropped the same way a missing resource is, and the ranks close up.
     *
     * <p>Both are the same line of code with two different reasons — one row cannot be named, the other
     * cannot be scored — and the interesting placement is that the unnameable row sits <em>between</em> the
     * two survivors. A provider that numbered rows as it read them and filtered afterwards reports 1 and 3
     * and leaves place 2 belonging to a player who is not on the board, and the client is handed those
     * numbers as fact. An absent {@code id} and an unparseable one are both asserted, because they fail
     * differently: {@code getUUID} would answer null for either, and only parsing both explicitly turns
     * them into the one answer the provider can act on.
     */
    @Test
    void dropsRowsWhosePlayerIdCannotBeRecoveredWithoutLeavingAHoleInTheRanks() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringFind(List.of(
                moneyAtAnyIndex(FIRST, 1, 18),
                // Present but unparseable.
                LeaderboardTestFixture.document("id", "not-a-uuid", "inventory",
                        Map.of("items", Map.of("other",
                                List.of(PlayerLeaderboardTestFixture.resourceElement(MONEY, 9, 9))))),
                moneyAtAnyIndex(SECOND, 1, 3),
                // Absent altogether.
                LeaderboardTestFixture.document("inventory", Map.of("items", Map.of("other",
                        List.of(PlayerLeaderboardTestFixture.resourceElement(MONEY, 5, 5)))))));
        var provider = new PlayerResourceLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(PlayerLeaderboardTestFixture.resourceColumn(MONEY, true)));

        List<LeaderboardEntry> entries = provider.loadEntries(leaderboard).join();

        assertEquals(List.of(FIRST, SECOND), playerIdsOf(entries),
                "an unparseable id and a missing id must both be dropped, and the unparseable row holds by far the "
                        + "most money — so a provider that ranked before recovering the id would keep it and drop "
                        + "the wrong row instead");
        assertEquals(List.of(1L, 2L), ranksOf(entries),
                "the dropped row sits between the survivors, so numbering rows as they were read would report 1 "
                        + "and 3 and leave place 2 owned by a player who is not on the board");
    }

    /**
     * A resource whose stored value is missing or half-written is not a rankable row.
     *
     * <p>Different from a player who does not hold the resource at all, and worth separating because the
     * two are reached by different code: here the element is present and named correctly, so the failure is
     * in composing its value. A {@code BigNumber} needs both halves — reading a missing exponent as zero
     * would put a player holding {@code 1E18} on the board with {@code 1} — and a row whose value cannot be
     * composed has no score, so it is dropped rather than rendered as a zero or a blank that would take a
     * place on a board of players who really do have that resource.
     */
    @Test
    void dropsRowsWhoseResourceValueIsMissingOrHalfWritten() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringFind(List.of(
                PlayerLeaderboardTestFixture.playerDocumentWithResources(FIRST, List.of(
                        // A value with no exponent at all.
                        PlayerLeaderboardTestFixture.resourceElementWithValue(MONEY, Map.of("mantissa", 1.5)))),
                // A value document that is not a value.
                PlayerLeaderboardTestFixture.playerDocumentWithResources(SECOND, List.of(
                        PlayerLeaderboardTestFixture.resourceElementWithValue(MONEY, "lots"))),
                moneyAtAnyIndex(THIRD, 1, 18)));
        var provider = new PlayerResourceLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(PlayerLeaderboardTestFixture.resourceColumn(MONEY, true)));

        List<LeaderboardEntry> entries = provider.loadEntries(leaderboard).join();

        assertEquals(List.of(THIRD), playerIdsOf(entries),
                "an element named money whose value cannot be composed is not a score: reading the missing half as "
                        + "zero would rank 1E18 as 1, and a non-numeric value would render as zero — both are "
                        + "confident answers to a document that holds no answer");
        assertEquals(List.of(1L), ranksOf(entries),
                "one surviving row is rank 1, not rank 3: the dropped rows are gone before the numbering, so the "
                        + "board never shows a place nobody holds");
    }

    /**
     * The targeted overload takes each id from the argument, reads the cached document synchronously and
     * copies the ranks the leaderboard recorded.
     *
     * <p>All three are the reasons this overload can exist at all. The id comes from the argument because
     * the requested player is by definition the player the cell belongs to, and the cached copy is a
     * snapshot of whatever was last written — one of the two fixtures below carries no {@code id} at all
     * and the other names somebody else, so a provider reading it back would drop one row and file the
     * other under the wrong player. The rank is copied because this provider has no opinion about who is
     * ahead of whom; it was given the player set. And the read is {@code requestCachedData(UUID)} because
     * the refresh path only ever holds ids, so a Bukkit-typed read is not available to it.
     *
     * <p>A player with no cached document is absent rather than blank, and the result keeps the requested
     * order — the assembler zips these rows onto players positionally.
     */
    @Test
    void keysTheTargetedResultByTheIdItWasGiven() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringCached(Map.of(
                SECOND, moneyAtAnyIndex(SECOND, 1, 18),
                // A cached copy naming a different player: not the thing that decides whose row this is.
                THIRD, moneyAtAnyIndex(FIRST, 2, 2)));
        var provider = new PlayerResourceLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(PlayerLeaderboardTestFixture.resourceColumn(MONEY, true)), 10,
                Map.of(SECOND, 4L, THIRD, 7L));

        Map<UUID, LeaderboardEntry> entries =
                provider.loadEntries(leaderboard, List.of(SECOND, THIRD, FOURTH)).join();

        assertEquals(0, playerDataService.findCalls(),
                "the targeted overload is given the players already on the board; re-ranking to rediscover them "
                        + "reads every player document holding any item, once per self request");
        assertEquals(0, playerDataService.requestDataCalls(),
                "a refresh holds ids and never a Bukkit player, and the Player-typed read is the per-player fetch "
                        + "this overload has no reason to make");
        assertEquals(List.of(SECOND, THIRD, FOURTH), playerDataService.cachedDataRequests(),
                "every requested player needs its own cached read, in the order they were given");
        assertEquals(List.of(SECOND, THIRD), List.copyOf(entries.keySet()),
                "FOURTH has no cached document at all and the caller renders a blank cell for it; THIRD's copy "
                        + "holds FIRST's money, so a provider reading the id back out of the document would move "
                        + "that row to the wrong player with that player's numbers on it");
        assertEquals(SECOND, entries.get(SECOND).playerId(),
                "the id comes from the argument the caller asked about, not from whatever the cached copy holds");
        assertEquals(4L, entries.get(SECOND).rank(),
                "a ranked player's place must be copied from the leaderboard, not rediscovered here");
        assertEquals(7L, entries.get(THIRD).rank(),
                "each entry carries the rank the leaderboard recorded for the id that was requested, so a row "
                        + "cannot inherit the place of whoever its cached copy used to belong to");
        assertEquals(List.of("1000000000000000000"), entries.get(SECOND).cells(),
                "the cached document renders through the column's own resource, found in the array the same way as "
                        + "in the ranking pass");
        assertEquals(List.of("200"), entries.get(THIRD).cells(),
                "THIRD's own value has to reach THIRD's row: the numbers in a cached copy are only the right "
                        + "numbers if they are attached to the player they were asked about");
    }

    /**
     * A column with no usable resource name is rejected at build time.
     *
     * <p>Nothing downstream could stand in for the check: a name matches no element of the array, so every
     * document reads as "this player does not hold it" and the board comes out empty. An empty board reads
     * as "nobody has that resource yet", which looks like a data problem and gets investigated as one
     * rather than as the missing config line that caused it. A blank name is what an empty config value
     * deserialises to and behaves identically, so it is asserted separately.
     */
    @Test
    void rejectsAColumnWithNoResourceNameAtBuildTime() {
        var provider = new PlayerResourceLeaderboardDataProvider(
                PlayerLeaderboardTestFixture.answeringFind(List.of()));
        var rankColumn = PlayerLeaderboardTestFixture.resourceColumn(MONEY, true);

        IllegalArgumentException missing = assertThrows(IllegalArgumentException.class,
                () -> provider.validate(PlayerLeaderboardTestFixture.resourceColumn(null, false), rankColumn),
                "a column naming no resource matches no element of the array, so every player is dropped and the "
                        + "board is empty — which reads as \"nobody has that resource yet\" rather than as the "
                        + "configuration mistake it is");
        assertTrue(missing.getMessage().contains("resource"),
                "the message has to name what is missing, or the author is left guessing between resource, path, "
                        + "criterion and period: " + missing.getMessage());
        assertTrue(missing.getMessage().contains("null"),
                "the message has to carry the value it rejected, so a generated or defaulted resource name is "
                        + "recognisable: " + missing.getMessage());

        IllegalArgumentException blank = assertThrows(IllegalArgumentException.class,
                () -> provider.validate(PlayerLeaderboardTestFixture.resourceColumn("  ", false), rankColumn),
                "a blank name is not a name: it is what an empty config value deserialises to, and it matches no "
                        + "element either");
        assertTrue(blank.getMessage().contains("resource"),
                "the blank-resource rejection has to name the field too, for the same reason: " + blank.getMessage());
    }

    /**
     * A column naming a resource is accepted.
     *
     * <p>The counterpart to {@link #rejectsAColumnWithNoResourceNameAtBuildTime()}: a validation hook that
     * rejected everything would pass that test on its own and break every working board. Nothing is
     * asserted because nothing is returned — reaching the end of the method <em>is</em> the expectation, and
     * an assertion would have to be about the provider rather than about its answer.
     */
    @Test
    void acceptsAColumnThatNamesAResource() {
        var provider = new PlayerResourceLeaderboardDataProvider(
                PlayerLeaderboardTestFixture.answeringFind(List.of()));
        var rankColumn = PlayerLeaderboardTestFixture.resourceColumn(MONEY, true);

        provider.validate(rankColumn, rankColumn);
        provider.validate(PlayerLeaderboardTestFixture.resourceColumn(GEM, false), rankColumn);
    }

    /**
     * A board must declare exactly one ranking column served by this provider, and say which board and how
     * many it found when it does not.
     *
     * <p>Repeated from the ranking pass rather than left to {@code LeaderboardService} because this
     * provider needs the ranking column's resource to score anything: a wrong guess here would silently rank
     * by a different resource than the board is ordered by, and the board would still render.
     */
    @Test
    void rejectsABoardWithoutExactlyOneRankingResourceColumn() {
        var provider = new PlayerResourceLeaderboardDataProvider(
                PlayerLeaderboardTestFixture.answeringFind(List.of()));

        IllegalStateException none = assertThrows(IllegalStateException.class,
                () -> provider.loadEntries(LeaderboardTestFixture.leaderboard(
                        List.of(PlayerLeaderboardTestFixture.resourceColumn(MONEY, false)))).join(),
                "with no ranking column there is no resource to order by, and a provider that guessed one would "
                        + "produce a board ordered by a column the author never declared");
        assertTrue(none.getMessage().contains(PlayerResourceLeaderboardDataProvider.KEY),
                "the message has to name the provider that rejected the board, because a column's own provider key "
                        + "is all a reader of the config has to go on: " + none.getMessage());

        IllegalStateException two = assertThrows(IllegalStateException.class,
                () -> provider.loadEntries(LeaderboardTestFixture.leaderboard(List.of(
                        PlayerLeaderboardTestFixture.resourceColumn(MONEY, true),
                        PlayerLeaderboardTestFixture.resourceColumn(GEM, true)))).join(),
                "two ranking columns of the same provider leave the order ambiguous, and picking the first in "
                        + "declaration order would silently rank the board by one of them");
        assertTrue(two.getMessage().contains("2"),
                "the message has to say how many it found, or the author cannot tell a duplicate column from one "
                        + "on another provider: " + two.getMessage());
    }

    /**
     * Two players holding equal money both stay on the board, in the order they were read.
     *
     * <p>Every magnitude is a tie somewhere — {@code 1E2} and {@code 100} are the same number — so a tie is
     * not an edge case but the normal state of a resource board, where round numbers are what players
     * accumulate. The sort is stable, so tied rows keep the order the database answered in rather than an
     * arbitrary one: a board whose tied rows reshuffle every refresh is a board nobody can reason about, and
     * one that drops a tied row leaves a hole in the ranks.
     */
    @Test
    void keepsTiedResourcesAsSeparateRowsInTheOrderTheyWereRead() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringFind(List.of(
                moneyAtAnyIndex(FIRST, 1, 2),
                moneyAtAnyIndex(SECOND, 1, 2),
                moneyAtAnyIndex(THIRD, 1, 2)));
        var provider = new PlayerResourceLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(PlayerLeaderboardTestFixture.resourceColumn(MONEY, true)));

        List<LeaderboardEntry> entries = provider.loadEntries(leaderboard).join();

        assertEquals(List.of(FIRST, SECOND, THIRD), playerIdsOf(entries),
                "three players holding identical money are three rows in the order they were read, not one row and "
                        + "not a reshuffle — a sort that was not stable would pass this only by luck");
        assertEquals(List.of(1L, 2L, 3L), ranksOf(entries),
                "and they are numbered consecutively, because the board renders the rank rather than the value");
        assertEquals(List.of("100", "100", "100"),
                entries.stream().map(entry -> entry.cells().get(0)).toList(),
                "each tied row carries its own value, so a shared cell would be visible as one row's number on "
                        + "another's row");
    }

    /**
     * Two providers' answers are unreachable from one test method, so this only pins the one that is not:
     * the ranking column is the column the board is ordered by, and this provider reads it off its own
     * columns rather than being handed a path.
     *
     * <p>A board mixing a {@code player_resource} ranking column with a {@code player} display name column is
     * the ordinary layout, and it is what proves the provider's cells stay aligned to <em>its own</em>
     * columns: the display name column is not served here, so the entry carries one cell for one served
     * column and no more, whatever the board's total width is.
     */
    @Test
    void fillsOnlyTheColumnsItServesOnABoardThatAlsoHasADisplayNameColumn() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringFind(List.of(
                moneyAtAnyIndex(FIRST, 1, 18)));
        var provider = new PlayerResourceLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(List.of(
                LeaderboardTestFixture.displayNameColumn(),
                PlayerLeaderboardTestFixture.resourceColumn(MONEY, true),
                PlayerLeaderboardTestFixture.resourceColumn(GEM, false)));

        List<LeaderboardEntry> entries = provider.loadEntries(leaderboard).join();

        assertEquals(2, entries.get(0).cells().size(),
                "three declared columns, two of them served here: the entry must carry one cell per SERVED column, "
                        + "because the assembler indexes the k-th served column into cell k and an extra cell would "
                        + "shift the display name onto the money column's value");
        assertEquals(List.of("1000000000000000000", "100"), entries.get(0).cells(),
                "and the two cells are the two resources, in the order this provider was asked for them — which is "
                        + "the order the assembler will place them at, not the board's column order");
    }

    /**
     * Guards the fixture itself: the section really is an array whose elements are not documents.
     *
     * <p>{@code IDocument} has no list accessor at all, so an array comes back as whatever the JSON parser
     * produced — here Gson's {@code LinkedTreeMap}, which is why the provider has to convert each element
     * before reading it. A fixture that handed back {@code IDocument} elements would let an implementation
     * that assumed documents pass every other test in this file, so the runtime type is pinned here and the
     * assertion that {@code getDocument} answers null for an array is pinned with it: that is the read an
     * implementation reaches for first and the reason it has to reach for something else.
     */
    @Test
    void theSectionIsAnArrayOfMapsAndNotADocument() {
        IDocument document = moneyAtAnyIndex(FIRST, 1, 18);
        IDocument items = document.getDocument("inventory").getDocument("items");

        assertNull(items.getDocument("other"),
                "getDocument answers null for a list, so an implementation that read the section that way would "
                        + "find nothing at all and every row would go blank with no error");
        List<?> section = items.get("other", List.class);
        assertEquals(3, section.size(),
                "the section holds one element per resource the player has, and the fixture writes three");
        assertTrue(section.get(0) instanceof Map,
                "the elements are plain maps rather than documents — a document loaded with fromJson is "
                        + "Gson-parsed, and this is what the provider has to handle: " + section.get(0).getClass());
    }

}
