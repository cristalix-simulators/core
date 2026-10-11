package dev.matswuuu.simulator.leaderboard;

import dev.matswuuu.simulator.leaderboard.config.LeaderboardColumnDefinition;
import dev.matswuuu.simulator.leaderboard.provider.LeaderboardEntry;
import dev.matswuuu.simulator.leaderboard.provider.PlayerLeaderboardDataProvider;
import dev.matswuuu.simulator.number.BigNumber;
import org.junit.jupiter.api.Test;
import ru.cristalix.core.database.FindOptions;
import ru.cristalix.core.database.document.IDocument;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins what {@link LeaderboardColumnDefinition#isBigNumber()} changes about
 * {@link PlayerLeaderboardDataProvider}: it is ranked in Java instead of by Mongo, and it renders the
 * composed value.
 *
 * <p>Every failure mode of a {@code BigNumber} column is silent. A {@link BigNumber} is stored as
 * {@code {mantissa, exponent}} and its value is neither field: sort the ranking column on {@code path}
 * and Mongo compares whole objects, and read {@code path} as a plain number and the read answers
 * {@code null}, so the column goes blank. Neither throws, neither logs, and both leave a board that
 * renders in the expected shape. Worse is the answer that looks right: a compound key of
 * {@code path.exponent} then {@code path.mantissa} is the correct key in principle and is delivered in
 * the wrong order for half of all paths, because {@code IDocument} stores its entries in a hash map and
 * the database layer copies that map into the driver document, so the two keys arrive in the order
 * their <em>names</em> hash to rather than in the order they were written. A board that ranks by
 * mantissa first puts {@code 1E18} behind {@code 9E17} and displays both numbers correctly. That is why
 * the query here is asserted to carry no sort at all, and why the order assertions below are adversarial
 * about storage order rather than merely about values.
 *
 * <p>The stored documents are real {@code MongoDocument}s holding real nested maps, because the shape
 * under test <em>is</em> the shape — a fixture writing {@code exponent} on the parent instead of inside
 * a sub-document would make every assertion here answer the wrong way.
 */
class PlayerLeaderboardBigNumberColumnTest {

    private static final UUID FIRST = UUID.fromString("00000000-0000-0000-0000-0000000000f1");
    private static final UUID SECOND = UUID.fromString("00000000-0000-0000-0000-0000000000f2");
    private static final UUID THIRD = UUID.fromString("00000000-0000-0000-0000-0000000000f3");
    private static final UUID FOURTH = UUID.fromString("00000000-0000-0000-0000-0000000000f4");

    /**
     * A path onto a {@code {mantissa, exponent}} object, nested twice, so the segment walk every path in
     * this suite relies on is three segments deep. A top-level path would not exercise it.
     *
     * <p>Which paths a compound sort used to arrive at Mongo the wrong way round for is a property of
     * how their two keys hash, so it varies per path and is not something this fixture can choose; the
     * point of removing the compound sort is that no path is asked to sort at all any more, which is
     * asserted directly rather than through any one path's luck.
     */
    private static final String BIG_PATH = "lootBoxStore.money.value";

    private static final String PLAIN_PATH = "rebirthStore.rebirthPoints";

    private static IDocument bigNumberDocument(UUID playerId, double mantissa, long exponent) {
        return PlayerLeaderboardTestFixture.playerDocument(playerId,
                "lootBoxStore", Map.of("money", Map.of("value",
                        PlayerLeaderboardTestFixture.bigNumber(mantissa, exponent))));
    }

    private static List<UUID> playerIdsOf(List<LeaderboardEntry> entries) {
        return entries.stream().map(LeaderboardEntry::playerId).toList();
    }

    private static List<Long> ranksOf(List<LeaderboardEntry> entries) {
        return entries.stream().map(LeaderboardEntry::rank).toList();
    }

    private static List<String> cellsOf(List<LeaderboardEntry> entries) {
        return entries.stream().map(entry -> entry.cells().get(0)).toList();
    }

    /** One board's single cell, for one column. */
    private static String singleCellOf(LeaderboardColumnDefinition column, IDocument document) {
        var provider = new PlayerLeaderboardDataProvider(PlayerLeaderboardTestFixture.answeringFind(
                List.of(document)));
        return provider.loadEntries(LeaderboardTestFixture.leaderboard(List.of(column)))
                .join().get(0).cells().get(0);
    }

    /**
     * A {@code bigNumber} ranking column asks Mongo for no sort and no limit at all.
     *
     * <p><b>This is the assertion the whole file turns on.</b> The only order Mongo can be asked for that
     * is close is a compound key of {@code path.exponent} then {@code path.mantissa}, and it is wrong
     * for half of all paths: {@link ru.cristalix.core.database.document.IDocument} stores its entries in
     * a hash map, {@code MongoDatabase#toDocument} copies that map straight into the driver document,
     * and the order the two keys reach Mongo in is therefore decided by how their names hash rather than
     * by the order they were written in. It is deterministic — it does not vary between runs, so nothing
     * about the board looks intermittent — and it puts {@code 1E18} behind {@code 9E17} on those paths,
     * while displaying both values correctly. So the two-argument {@code find} is required here: the
     * options overload could only carry a sort key that cannot express the order, and a limit would
     * truncate the leaders away before anything has been ranked.
     *
     * <p>The query itself is asserted alongside the absence of the options, because a provider that
     * dropped the {@code exists(path, true)} filter in reaching for the two-argument overload would
     * still pass on the options alone: Mongo sorts a missing field as null and orders nulls last, so
     * every player who has never held the value would be read and then have to be dropped.
     */
    @Test
    void queriesWithNeitherSortNorLimitWhenTheColumnDeclaresABigNumber() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringFind(List.of(
                bigNumberDocument(FIRST, 1, 18),
                bigNumberDocument(SECOND, 9, 17)));
        var provider = new PlayerLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(PlayerLeaderboardTestFixture.playerBigNumberColumn(BIG_PATH, true)), 25);

        provider.loadEntries(leaderboard).join();

        assertEquals(1, playerDataService.findCalls(),
                "every column this provider serves reads a path out of the documents the ranking query already "
                        + "returned, so a second query would answer with a possibly different snapshot of the "
                        + "same players");
        IDocument query = playerDataService.lastQuery();
        assertEquals(Set.of(BIG_PATH), query.keys(),
                "the ranking path may be the only filter: a second, unrelated filter would silently drop players "
                        + "who are legitimately on the board");
        assertEquals(Boolean.TRUE, query.getDocument(BIG_PATH).getBoolean("$exists"),
                "players who have never held this value must not be read at all, and the filter that says so is "
                        + "the one thing this query may still carry");
        assertNull(playerDataService.lastFindOptions(),
                "a BigNumber is a {mantissa, exponent} object and Mongo cannot be given the order of it: one key on "
                        + "the path compares whole objects, and the two-key version arrives exponent-first or "
                        + "mantissa-first depending on how the key names hash, which is wrong for half of all "
                        + "paths — so this pass must send no FindOptions at all, and no limit either, since "
                        + "truncating before ranking would spend the entries limit on whichever documents came back "
                        + "first and the real leaders would never be read");
    }

    /**
     * A column that does not declare {@code bigNumber} keeps the one descending key and the limit it
     * always had.
     *
     * <p>The counterpart to the case above, and the reason that case cannot be passed by always dropping
     * the options: a plain numeric column <em>can</em> be ordered by the database, and that is what keeps
     * this pass a bounded top-N query instead of a read of the whole collection. Every field of the
     * options is asserted — the key set, its direction, the limit, the absent skip — because each is an
     * independent way to get a board that looks plausible and is not, and because a provider that "fixed"
     * the compound sort by reaching for the two-argument find everywhere would keep both of these cases
     * passing except this one.
     *
     * <p>The key set is asserted rather than a count, so a provider that added the {@code .exponent} or
     * {@code .mantissa} halves as a tiebreaker would be caught: those two fields do not exist on this
     * document at all, so every row would sort as a missing value and the board would be ordered by
     * nothing.
     */
    @Test
    void keepsTheSingleSortKeyAndTheLimitForAColumnThatDoesNotDeclareABigNumber() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringFind(List.of(
                PlayerLeaderboardTestFixture.playerDocument(FIRST, "rebirthStore", Map.of("rebirthPoints", 1200))));
        var provider = new PlayerLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(PlayerLeaderboardTestFixture.playerDocumentColumn(PLAIN_PATH, true)), 25);

        provider.loadEntries(leaderboard).join();

        FindOptions options = playerDataService.lastFindOptions();
        IDocument sort = options.getSort();
        assertEquals(Set.of(PLAIN_PATH), sort.keys(),
                "a plain number is held in the field itself, so the BigNumber halves address two fields that do not "
                        + "exist: every document sorts as a missing value and the board is ordered by nothing at all");
        assertEquals(-1, sort.get(PLAIN_PATH, Number.class).intValue(),
                "the sort key must be the ranking path, descending — ascending puts the worst player on top");
        assertEquals(25, options.getLimit(),
                "the plain path is the one case Mongo can order, so the fetch must stay a bounded top-N query "
                        + "rather than a read of the whole player collection");
        assertNull(options.getSkip(),
                "this pass is the top of the board rather than a page of it: a skip would push the leaders off "
                        + "the board entirely");
    }

    /**
     * The order is the numeric one, and the {@code 9E17} / {@code 1E18} pair is what pins it.
     *
     * <p>Both values are normal for {@link BigNumber}: {@code new BigNumber(9, 17)} and
     * {@code new BigNumber(1, 18)} are exactly how nine hundred quadrillion and a quintillion are stored,
     * mantissas of 9 and 1 inside {@code [1, 10)}. The mantissas therefore order these two the
     * <em>opposite</em> way round to the numbers, and the fixture writes them so that the storage order
     * agrees with the wrong answer: {@code 9E17} first. A provider that left the order as the database
     * answered it, or one that asked Mongo for a compound sort on a path whose two keys reach the
     * database mantissa-first, reports {@code FIRST} above {@code SECOND} — which is the assertion this
     * test exists to make fail. The correct order is {@code SECOND}, because 18 beats 17.
     *
     * <p>The first two assertions pin the setup itself — that the mantissas really do order this pair the other
     * way round, and that the numbers really are unequal — so a fixture that stopped being adversarial
     * would leave the order assertions proving nothing. The last one pins the composition of each stored
     * pair, read back through the provider from real rendered output, so what is compared is what the
     * provider built out of the stored pair rather than the pair the fixture wrote.
     */
    @Test
    void ranksOneQuintillionAboveNineHundredQuadrillionEvenThoughItsMantissaIsSmaller() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringFind(List.of(
                // Deliberately in the order a mantissa-first sort would produce: the larger mantissa first.
                bigNumberDocument(FIRST, 9, 17),
                bigNumberDocument(SECOND, 1, 18)));
        var provider = new PlayerLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(PlayerLeaderboardTestFixture.playerBigNumberColumn(BIG_PATH, true)), 25);

        List<LeaderboardEntry> entries = provider.loadEntries(leaderboard).join();

        assertTrue(new BigNumber(9, 17).getMantissa() > new BigNumber(1, 18).getMantissa(),
                "the setup is only meaningful if the two mantissas really do order the other way round: this is the "
                        + "case a mantissa-first sort gets backwards, so a fixture that stopped being adversarial "
                        + "would leave the order assertion below proving nothing");
        assertTrue(new BigNumber(1, 18).compareTo(new BigNumber(9, 17)) > 0,
                "one quintillion is more than nine hundred quadrillion even though its mantissa is the smaller of "
                        + "the two, and the dependency that makes it safe is BigNumber's constructor pinning the "
                        + "mantissa to [1, 10)");
        assertEquals(List.of(SECOND, FIRST), playerIdsOf(entries),
                "the fixture stored 9E17 first and 1E18 second, so this pins that the order is the numeric one: the "
                        + "exponent decides the magnitude and every mantissa is below ten. A provider that asked "
                        + "Mongo for the compound sort key would put FIRST on top for half of all paths, and one "
                        + "that did not sort at all would pass here only because the fixture's storage order is the "
                        + "wrong answer's order");
        assertEquals(List.of(1L, 2L), ranksOf(entries),
                "the sort decides the row order and the rank follows it, so rank 1 is the quintillion and not the "
                        + "player the database happened to answer first");
        List<BigNumber> composed = entries.stream()
                .map(entry -> new BigNumber(Double.parseDouble(entry.cells().get(0))))
                .toList();
        assertEquals(List.of(new BigNumber(1, 18), new BigNumber(9, 17)), composed,
                "each row renders the value composed from its own stored pair, in rank order — not into a mantissa, "
                        + "an exponent, or the two concatenated, and not the previous row's value");
    }

    /**
     * The {@code entriesLimit} is applied after the ranking, not to the query.
     *
     * <p>The leader is written <em>last</em> in the order the documents are handed over, which is the only
     * way this test can see the difference: a limit on the query would spend the whole budget on whichever
     * documents came back first and would never read the actual leader at all, so the board would carry
     * the two poorest players and the richest one would be on no rank whatsoever. That is the one failure
     * mode a bounded top-N query cannot avoid once the ordering has moved into Java, and it is silent —
     * the board is shorter than it should be and every row on it is a real player.
     *
     * <p>The values are far apart rather than close, so that a board holding the wrong two rows cannot be
     * confused with a board holding the right ones out of a tie.
     */
    @Test
    void appliesTheEntriesLimitAfterRankingSoTheLeaderIsNeverTruncatedAway() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringFind(List.of(
                // The three poorest, in storage order, and the leader last.
                bigNumberDocument(FIRST, 1, 2),
                bigNumberDocument(SECOND, 2, 2),
                bigNumberDocument(THIRD, 3, 2),
                bigNumberDocument(FOURTH, 1, 30)));
        var provider = new PlayerLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(PlayerLeaderboardTestFixture.playerBigNumberColumn(BIG_PATH, true)), 2);

        List<LeaderboardEntry> entries = provider.loadEntries(leaderboard).join();

        assertEquals(List.of(FOURTH, THIRD), playerIdsOf(entries),
                "the leader is last in storage order and must still be rank 1, with the second-richest behind him: a "
                        + "limit applied to the query would have returned FIRST and SECOND and put 1E30 on no rank "
                        + "at all");
        assertEquals(List.of(1L, 2L), ranksOf(entries),
                "a board limited to two rows is numbered 1 and 2 — the truncation must not leave a hole where the "
                        + "third player would have been");
        assertEquals(2, entries.size(),
                "the entries limit is the board's own size, so a provider that ignored it would render four rows on "
                        + "a two-row board");
    }

    /**
     * Rows that cannot be named or cannot be scored are dropped, and the ranks close up over what is left.
     *
     * <p>Two reasons to drop and two shapes for the first one. An unrecoverable player id means the row
     * cannot be attributed to a player at all, and an absent or unparseable {@code id} fails differently
     * from a parsable one that is not a UUID. Both are asserted, and the unparseable row sits <em>between</em>
     * the survivors and holds the largest value of all three, so a provider that numbered rows as it read
     * them and filtered afterwards reports 1 and 3, leaves place 2 owned by a player who is not on the
     * board, and has already spent the top rank on a row it then discards.
     *
     * <p>A missing or half-written {@code BigNumber} is the other reason: the element is there and
     * correctly named, but the value has no score, so it cannot be ranked. Defaulting the missing half
     * would put a player holding {@code 1E18} on the board with {@code 1} — a confident answer to a
     * document that holds none — and giving it a blank cell would take a place from players who really do
     * have the value.
     */
    @Test
    void dropsUnnameableAndUnscorableRowsWithoutLeavingAHoleInTheRanks() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringFind(List.of(
                PlayerLeaderboardTestFixture.playerDocument(FIRST,
                        "lootBoxStore", Map.of("money", Map.of("value",
                                PlayerLeaderboardTestFixture.bigNumber(1, 17)))),
                // Present but unparseable, and the richest of the three.
                LeaderboardTestFixture.document("id", "not-a-uuid",
                        "lootBoxStore", Map.of("money", Map.of("value",
                                PlayerLeaderboardTestFixture.bigNumber(9, 30)))),
                PlayerLeaderboardTestFixture.playerDocument(SECOND,
                        "lootBoxStore", Map.of("money", Map.of("value",
                                PlayerLeaderboardTestFixture.bigNumber(1, 3)))),
                // Named and correctly shaped, but the exponent half was never written.
                PlayerLeaderboardTestFixture.playerDocument(THIRD,
                        "lootBoxStore", Map.of("money", Map.of("value", Map.of("mantissa", 1.5)))),
                // Absent id altogether, with a perfectly good value.
                LeaderboardTestFixture.document("lootBoxStore", Map.of("money", Map.of("value",
                        PlayerLeaderboardTestFixture.bigNumber(1, 9))))));
        var provider = new PlayerLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(PlayerLeaderboardTestFixture.playerBigNumberColumn(BIG_PATH, true)));

        List<LeaderboardEntry> entries = provider.loadEntries(leaderboard).join();

        assertEquals(List.of(FIRST, SECOND), playerIdsOf(entries),
                "an unparseable id, an absent id and an uncomposable value are three different ways of not being a "
                        + "rankable row: neither unnameable row may reach the board, and neither may the row whose "
                        + "exponent is missing — which would otherwise rank 1E18 as 1.5");
        assertEquals(List.of(1L, 2L), ranksOf(entries),
                "the dropped rows sit between and around the survivors, so numbering rows as they were read would "
                        + "report 1 and 4 and leave places 2 and 3 owned by players who are not on the board");
        assertEquals(List.of("100000000000000000", "1000"), cellsOf(entries),
                "each surviving row shows its own value, so a board whose cells were rendered from the wrong row's "
                        + "document cannot pass on the ids and ranks alone");
    }

    /**
     * Equal magnitudes keep the order the database answered in, and neither row is renamed or dropped.
     *
     * <p>A tie is the case no ordering can resolve, whether it was decided by Mongo or here. Both documents
     * hold {@code 1E18}, so any order between them is correct and what has to hold is that both are on the
     * board with contiguous ranks and their own values — a provider that deduplicated by value, or dropped
     * one of two rows it could not tell apart, would produce a board of one row here. The sort is stable,
     * so the order between them is the order the documents arrived in rather than an arbitrary one: a
     * board whose tied rows reshuffle every refresh is a board nobody can reason about.
     */
    @Test
    void keepsTwoPlayersOnTiedMagnitudesAsTwoRowsWithContiguousRanks() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringFind(List.of(
                bigNumberDocument(FIRST, 1, 18),
                bigNumberDocument(SECOND, 1, 18)));
        var provider = new PlayerLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(PlayerLeaderboardTestFixture.playerBigNumberColumn(BIG_PATH, true)));

        List<LeaderboardEntry> entries = provider.loadEntries(leaderboard).join();

        assertEquals(List.of(FIRST, SECOND), playerIdsOf(entries),
                "two players holding exactly the same value are two rows: dropping or merging one would give a "
                        + "board with a hole in it and no player in that place");
        assertEquals(List.of(1L, 2L), entries.stream().map(LeaderboardEntry::rank).toList(),
                "a tie must still produce two consecutive ranks, since the board renders the rank and not the value");
        assertEquals(List.of("1000000000000000000", "1000000000000000000"),
                entries.stream().map(entry -> entry.cells().get(0)).toList(),
                "each tied row has to carry its own value, so the display cannot be mistaken for a shared cell");
    }

    /**
     * A {@code bigNumber} column renders the composed value through each of the three formats.
     *
     * <p>Rendered output is asserted rather than the {@link Number} handed to the format, because the
     * conversion is the thing under test: {@code 1E18} is a perfectly ordinary value to store and an
     * {@code int} or a {@code long} anywhere on the way would have turned it into a different, plausible
     * number. All three formats are asserted because they are the three ways a board can ask to see the
     * same value, and a column that renders correctly under one of them proves nothing about the other
     * two — {@code RAW_NUMBER} in particular is the default a column carries without declaring one.
     *
     * <p>Both values are exactly representable in a double, so the output is exact and a test cannot
     * pass by rounding two wrong numbers onto the same string.
     */
    @Test
    void rendersTheComposedBigNumberThroughEachFormat() {
        assertEquals(List.of("1000000000000000000", "1000000000000000000", "1.000.000.000.000.000.000"),
                cellsOfEveryFormat(1, 18L),
                "a {mantissa, exponent} pair has to reach the format as mantissa * 10^exponent, because neither "
                        + "field holds that: the mantissa alone would render as 1 and the exponent alone as 18");
        assertEquals(List.of("150", "150", "150"), cellsOfEveryFormat(1.5, 2L),
                "1.5E2 is 150, and a provider multiplying the mantissa by ten twice, once, or not at all lands "
                        + "somewhere else — the formats differ enough for a wrong number to show");
    }

    /**
     * The same board three times over, once per {@link LeaderboardFormat}, so the assertion above is about
     * the three formats and not about one value read three ways.
     */
    private static List<String> cellsOfEveryFormat(double mantissa, long exponent) {
        List<String> cells = new ArrayList<>();
        for (LeaderboardFormat format : LeaderboardFormat.values()) {
            var column = PlayerLeaderboardTestFixture.playerBigNumberColumn(BIG_PATH, true);
            column.setFormat(format);
            cells.add(singleCellOf(column, bigNumberDocument(FIRST, mantissa, exponent)));
        }
        return cells;
    }

    /**
     * A missing, a half-written and a wrongly-flagged value all render blank rather than throwing.
     *
     * <p>All three have to be blank, and for the same reason: every {@link LeaderboardFormat} variant
     * dereferences its argument immediately, so a value reaching one as {@code null} takes down every
     * other row of the board from inside the row assembly, not just its own.
     *
     * <p>They are separate columns on one board, with a sixth column holding a plain number, so the
     * blanks are provably local — an implementation that gave up on the row would pass a one-column
     * version of this test, and one that blanked everything would fail the sixth cell.
     *
     * <p><b>The ranking column is deliberately one this document can answer for.</b> A {@code bigNumber}
     * column's unreadable <em>ranking</em> value is a different matter and is a row that cannot be ranked
     * at all: the ranking pass drops it, which
     * {@link #dropsUnnameableAndUnscorableRowsWithoutLeavingAHoleInTheRanks()} covers. What is pinned
     * here is the opposite direction — a column that reads nothing must not make the player unrankable,
     * and the fixture only proves that when the row survives on some other column.
     *
     * <p>The half-written case is the one that decides the reading: a missing exponent defaulted to zero
     * would render {@code 1E18} as {@code 1}, which is a number rather than an admission that the document
     * holds no value. The wrongly-flagged case is what an author who forgot the flag on a {@code BigNumber}
     * path sees — except that on a real board the flag's absence also changes the whole ranking pass, from
     * ranked in Java to handed to Mongo as a single sort key on a field holding an object, which is
     * {@link #keepsTheSingleSortKeyAndTheLimitForAColumnThatDoesNotDeclareABigNumber()}.
     */
    @Test
    void rendersAMissingHalfWrittenAndWronglyFlaggedBigNumberAsBlankCells() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringFind(List.of(
                PlayerLeaderboardTestFixture.playerDocument(THIRD,
                        // A readable value, so the row is rankable and stays on the board at all.
                        "lootBoxStore", Map.of(
                                "coins", Map.of("value", PlayerLeaderboardTestFixture.bigNumber(1, 18)),
                                // No value document at all under money, and no points under rebirthStore.
                                "money", Map.of(),
                                // A mantissa and no exponent.
                                "gem", Map.of("value", Map.of("mantissa", 1.5))),
                        "rebirthStore", Map.of("rebirthPoints", 1200),
                        // A plain number behind a bigNumber column.
                        "vipEndTime", 1740000000000L)));
        var provider = new PlayerLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(List.of(
                PlayerLeaderboardTestFixture.playerBigNumberColumn("lootBoxStore.coins.value", true),
                PlayerLeaderboardTestFixture.playerBigNumberColumn(BIG_PATH, false),
                PlayerLeaderboardTestFixture.playerBigNumberColumn("lootBoxStore.gem.value", false),
                PlayerLeaderboardTestFixture.playerBigNumberColumn("rebirthStore.points", false),
                PlayerLeaderboardTestFixture.playerBigNumberColumn("vipEndTime", false),
                PlayerLeaderboardTestFixture.playerDocumentColumn(PLAIN_PATH, false)));

        List<LeaderboardEntry> entries = provider.loadEntries(leaderboard).join();

        assertEquals(1, entries.size(),
                "the row is kept even though four of its five non-ranking columns read nothing: a column that reads "
                        + "nothing must not make the player unrankable, or a board with one mis-declared column goes "
                        + "empty rather than wrong");
        assertEquals(List.of("1000000000000000000", "", "", "", "", "1200"), entries.get(0).cells(),
                "the ranking column reads, and an absent value document, a value document missing its exponent and a "
                        + "plain number behind a bigNumber column are all blank cells, while the plain column on the "
                        + "same document still renders its own number — so the blanks are about the read and not "
                        + "about the row");
    }

    /**
     * A magnitude beyond a {@code double} renders as infinity, and the other two formats render the symbol
     * {@link java.text.DecimalFormat} prints for it.
     *
     * <p>Pinned rather than left as a caveat, because it is the documented cost of routing a
     * {@link BigNumber} through a {@code double}-based format and the reason a column with magnitudes like
     * this wants {@code SHORT_NUMBER}: the board's ordering is unaffected, since it is decided by the
     * stored exponent and never by the rendered text, but the text itself is the limit of a
     * {@code BigNumber} that goes on storing past it.
     *
     * <p>The alternative — substituting {@link BigNumber#format} — is rejected on purpose, and this test
     * is what says so: an identical {@code player_statistics} column reading the same magnitude renders
     * through the same {@code double}, so a {@code bigNumber} column that quietly formatted differently
     * would make the two providers' boards disagree about what a number looks like.
     */
    @Test
    void rendersAMagnitudeBeyondADoubleAsInfinityRatherThanReorderingTheRow() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringFind(List.of(
                bigNumberDocument(FIRST, 1, 400),
                bigNumberDocument(SECOND, 1, 18)));
        var provider = new PlayerLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(PlayerLeaderboardTestFixture.playerBigNumberColumn(BIG_PATH, true)));

        List<LeaderboardEntry> entries = provider.loadEntries(leaderboard).join();

        assertEquals(List.of(FIRST, SECOND), playerIdsOf(entries),
                "a value too large for a double is still a rankable value, and its row stays on the board: the "
                        + "exponent decides the order and neither row is dropped for being unprintable");
        assertEquals("Infinity", entries.get(0).cells().get(0),
                "RAW_NUMBER formats a double with a %f conversion, so past roughly 1.8e308 the value converts to "
                        + "Infinity and that is what the board shows — which is why such a column wants SHORT_NUMBER "
                        + "instead");
        assertEquals("1000000000000000000", entries.get(1).cells().get(0),
                "the player beside them is unaffected: one unprintable magnitude must not change what the rest of "
                        + "the board shows");
        assertTrue(BigNumber.format(new BigNumber(1, 400)).startsWith("1e400"),
                "BigNumber can still render the magnitude it holds, which is exactly why substituting it here was "
                        + "rejected: it would fix this column and make it format differently from every identical "
                        + "player_statistics column — " + BigNumber.format(new BigNumber(1, 400)));
    }

    /**
     * A {@code bigNumber} column is composed the same way on the targeted overload as in the ranking pass.
     *
     * <p>Both overloads build their cells from one method, so a change reaching only one of them would
     * leave the board's rows showing composed numbers while the player's own row showed something else —
     * the same value rendered two ways on the same board. The cached copies here carry no {@code id} at
     * all and name somebody else, so an implementation reading the id back out of the document would drop
     * one row and file the other under the wrong player, which the existing
     * {@link PlayerLeaderboardDataProvider} suite covers and this only has to not undo.
     */
    @Test
    void readsTheComposedBigNumberOnTheTargetedOverloadToo() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringCached(Map.of(
                FIRST, bigNumberDocument(FIRST, 1, 18),
                SECOND, PlayerLeaderboardTestFixture.playerDocument(SECOND,
                        "lootBoxStore", Map.of("money", Map.of("value",
                                PlayerLeaderboardTestFixture.bigNumber(3, 4))))));
        var provider = new PlayerLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(PlayerLeaderboardTestFixture.playerBigNumberColumn(BIG_PATH, true)), 10,
                Map.of(FIRST, 1L, SECOND, 2L));

        Map<UUID, LeaderboardEntry> entries =
                provider.loadEntries(leaderboard, List.of(SECOND, FIRST)).join();

        assertEquals(List.of(SECOND, FIRST), List.copyOf(entries.keySet()),
                "the result stays in the order the ids were requested, which is the order the assembler zips rows "
                        + "onto players in");
        assertEquals(List.of("30000"), entries.get(SECOND).cells(),
                "3E4 is 30000, and the targeted overload has to compose the pair exactly as the ranking pass does");
        assertEquals(List.of("1000000000000000000"), entries.get(FIRST).cells(),
                "1E18 composes to a quintillion, which is the value a money column exists to show");
        assertEquals(List.of(2L, 1L), List.of(entries.get(SECOND).rank(), entries.get(FIRST).rank()),
                "ranks are copied from the leaderboard for the id that was requested, so a self row cannot inherit "
                        + "a place from a cached document that used to belong to somebody else");
        assertEquals(0, playerDataService.findCalls(),
                "the targeted overload is given the players already on the board; re-ranking to rediscover them "
                        + "costs a top-rows query per self request and can only answer the wrong set");
    }

    /**
     * The flag is read per column rather than off the ranking column.
     *
     * <p>The shape a board actually uses is several {@code bigNumber} columns side by side plus a plain
     * one, and {@code cellIndexes} puts a column's cell at its position among the columns <em>this
     * provider</em> serves — so a provider that read the flag once, off the ranking column, would fill
     * the second cell from the first column's path or leave it blank, and the row would still have
     * exactly the right number of cells in it. Asserted cell by cell rather than by count, because a
     * count cannot see it.
     *
     * <p>The second column is the sharpest case available: the same path as the third, read twice on one
     * board with different declarations. One flag for the whole board cannot answer both, whatever it
     * happens to be.
     */
    @Test
    void readsTheFlagPerColumnRatherThanOffTheRankingColumn() {
        var playerDataService = PlayerLeaderboardTestFixture.answeringFind(List.of(
                PlayerLeaderboardTestFixture.playerDocument(FIRST,
                        "lootBoxStore", Map.of("money", Map.of("value",
                                PlayerLeaderboardTestFixture.bigNumber(1, 18))),
                        "rebirthStore", Map.of("rebirthPoints", 1200))));
        var provider = new PlayerLeaderboardDataProvider(playerDataService);
        var leaderboard = LeaderboardTestFixture.leaderboard(List.of(
                PlayerLeaderboardTestFixture.playerBigNumberColumn(BIG_PATH, true),
                PlayerLeaderboardTestFixture.playerBigNumberColumn(PLAIN_PATH, false),
                PlayerLeaderboardTestFixture.playerDocumentColumn(PLAIN_PATH, false)));

        List<LeaderboardEntry> entries = provider.loadEntries(leaderboard).join();

        assertEquals(3, entries.get(0).cells().size(),
                "three served columns must produce three cells — an entry with fewer renders every column past the "
                        + "missing one blank, and Wada carries no per-row column count to notice");
        assertEquals(List.of("1000000000000000000", "", "1200"), entries.get(0).cells(),
                "the same path declared twice on one board must read both ways: as a BigNumber it is blank, as a "
                        + "plain number it is 1200, and a provider taking the flag from the ranking column would "
                        + "hand both cells the same thing");
    }

}
