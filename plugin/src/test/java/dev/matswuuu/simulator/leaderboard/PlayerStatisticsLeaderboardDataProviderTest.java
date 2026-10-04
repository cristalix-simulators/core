package dev.matswuuu.simulator.leaderboard;

import dev.matswuuu.simulator.leaderboard.provider.LeaderboardEntry;
import dev.matswuuu.simulator.leaderboard.provider.PlayerStatisticsLeaderboardDataProvider;
import org.junit.jupiter.api.Test;
import ru.cristalix.core.database.document.IDocument;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Pins what {@link PlayerStatisticsLeaderboardDataProvider} asks the statistic service for, and how
 * it turns one response into board rows.
 *
 * <p>Two properties of the real {@code IPlayerStatisticService} drive everything here, and both are
 * invisible in a stub that answers generously.
 *
 * <p>The first is that one {@code requestRating(criterion, limit, period)} call hands back the whole
 * period map — a {@code Map<criterionName, value>} per sub-server and period — so the caller's
 * criterion only decides which map gets read. Every other column this provider serves reads a
 * criterion out of that same response, so a call per column would ask the very same question twice and
 * get the very same answer twice. That is why the ranking pass makes exactly one.
 *
 * <p>The second is that {@code MongoPlayerStatisticService} throws unconditionally from every
 * {@code requestRating} overload that takes a player id. A fake that answered those overloads would
 * keep a provider that reached for them green, and would then throw on a real server at the first
 * board refresh. {@link LeaderboardTestFixture.StubStatisticService} throws from them for the same
 * reason.
 */
class PlayerStatisticsLeaderboardDataProviderTest {

    private static final UUID FIRST = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID SECOND = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID THIRD = UUID.fromString("00000000-0000-0000-0000-000000000003");

    private static List<UUID> playerIdsOf(List<LeaderboardEntry> entries) {
        return entries.stream().map(LeaderboardEntry::playerId).toList();
    }

    private static List<Long> ranksOf(List<LeaderboardEntry> entries) {
        return entries.stream().map(LeaderboardEntry::rank).toList();
    }

    /**
     * A ranking pass is allowed to ask for exactly one thing: the top rows for the ranking column's
     * criterion, up to the board's entries limit, on the ranking column's period.
     *
     * <p>Asserted on all three arguments, not just the call count. A provider that asked for the
     * right thing the wrong number of times, or that asked for the right criterion at the hardcoded
     * limit, or on the wrong period, would each still make exactly one call — and each of those
     * renders a board that is quietly wrong rather than one that fails. The count alone is what the
     * "one fetch covers every column" property needs; the three arguments are what make the test
     * about <em>this</em> board.
     */
    @Test
    void ranksTheWholeBoardFromOneFetchOfTheRankingColumnsCriterion() {
        // LinkedHashMap, not Map.of: this test asserts the order of the rows that come back, and Map.of
        // randomises its iteration order per JVM run.
        Map<Long, IDocument> response = new LinkedHashMap<>();
        response.put(1L, LeaderboardTestFixture.statisticDocument(FIRST, "kills", 120));
        response.put(2L, LeaderboardTestFixture.statisticDocument(SECOND, "kills", 90));
        var statisticService = LeaderboardTestFixture.StubStatisticService.answeringRating(response);
        var provider = new PlayerStatisticsLeaderboardDataProvider(statisticService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(LeaderboardTestFixture.statisticColumn("kills", true)), 25);

        List<LeaderboardEntry> entries = provider.loadEntries(leaderboard).join();

        assertEquals(1, statisticService.ratingCalls(),
                "one fetch already carries every criterion of the period, so a second fetch is wasted work "
                        + "for every column the ranking column does not order by");
        assertEquals("kills", statisticService.lastCriterion(),
                "the fetch must be keyed on the criterion the ranking column declares");
        assertEquals(25, statisticService.lastLimit(),
                "the fetch must be bounded by the board's entries limit, or the response is a slice nobody asked for");
        assertEquals(LeaderboardTestFixture.PERIOD, statisticService.lastPeriod(),
                "the fetch must be on the ranking column's period, or every other statistic column reads a value "
                        + "that was never fetched");
        assertEquals(0, statisticService.uuidRatingCalls(),
                "the per-player requestRating overloads throw unconditionally in MongoPlayerStatisticService");
        assertEquals(List.of(FIRST, SECOND), playerIdsOf(entries),
                "the response rows carry their player id, so the board's rows are named");
    }

    /**
     * A row whose id cannot be recovered is dropped, not rendered.
     *
     * <p>Two unusable shapes are exercised rather than one, because they fail differently: a
     * {@code _id} that is present but unparseable, and an {@code _id} that is absent altogether. A
     * provider that guarded only the absent case would publish a null-keyed row for the unparseable
     * one, and {@code LeaderboardService} collects the ranks into a map — where a null key poisons
     * every later lookup for that player and {@code getPlayerRank} starts throwing instead of
     * answering -1.
     *
     * <p>The surviving row is asserted by id rather than only by count, so a provider that dropped
     * the wrong row — the parsable one, say — cannot pass.
     */
    @Test
    void dropsRowsWhosePlayerIdCannotBeRecovered() {
        Map<Long, IDocument> response = new LinkedHashMap<>();
        response.put(1L, LeaderboardTestFixture.statisticDocument(FIRST, "kills", 120));
        response.put(2L, LeaderboardTestFixture.document("_id", "not-a-uuid", "kills", 99));
        response.put(3L, LeaderboardTestFixture.document("kills", 42));
        var statisticService = LeaderboardTestFixture.StubStatisticService.answeringRating(response);
        var provider = new PlayerStatisticsLeaderboardDataProvider(statisticService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(LeaderboardTestFixture.statisticColumn("kills", true)));

        List<LeaderboardEntry> entries = provider.loadEntries(leaderboard).join();

        assertEquals(List.of(FIRST), playerIdsOf(entries),
                "a row with an unparseable _id and a row with no _id at all must both be dropped: neither can "
                        + "be attributed to a player, and a null key in the rank map breaks every later lookup");
        assertEquals(List.of(1L), ranksOf(entries),
                "dropping a row must leave the ranks of the rows that survived untouched");
    }

    /**
     * Row order is the rank order, not the order the response map happened to iterate.
     *
     * <p>The response is a {@code LinkedHashMap} built in the order 3, 1, 2, which is what an
     * unordered Mongo map routinely looks like. Nothing about that order is meaningful, and a provider
     * that streamed the entries without sorting would put third place on top of the board while
     * producing exactly the right set of rows — a bug no count assertion would catch.
     *
     * <p>Built in insertion order rather than with {@code Map.of}, which randomises iteration per JVM
     * run: with {@code Map.of} the unsorted implementation would pass whenever the factory happened
     * to hand back 1, 2, 3, and this test would be green about half the time.
     */
    @Test
    void ordersRowsByRankRatherThanByResponseOrder() {
        Map<Long, IDocument> responseInArrivalOrder = new LinkedHashMap<>();
        responseInArrivalOrder.put(3L, LeaderboardTestFixture.statisticDocument(THIRD, "kills", 40));
        responseInArrivalOrder.put(1L, LeaderboardTestFixture.statisticDocument(FIRST, "kills", 120));
        responseInArrivalOrder.put(2L, LeaderboardTestFixture.statisticDocument(SECOND, "kills", 90));
        var statisticService = LeaderboardTestFixture.StubStatisticService.answeringRating(responseInArrivalOrder);
        var provider = new PlayerStatisticsLeaderboardDataProvider(statisticService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(LeaderboardTestFixture.statisticColumn("kills", true)));

        List<LeaderboardEntry> entries = provider.loadEntries(leaderboard).join();

        assertEquals(List.of(1L, 2L, 3L), ranksOf(entries),
                "the response iterates 3,1,2 and the board must still read best-first");
        assertEquals(List.of(FIRST, SECOND, THIRD), playerIdsOf(entries),
                "the sorted ranks and the sorted rows must be the same rows: sorting the rank without moving the "
                        + "row it belongs to would swap two players' cells");
    }

    /**
     * A criterion the period map does not hold renders as a blank cell, not a throw and not
     * {@code "null"}.
     *
     * <p>The board's second column reads {@code wins}, and the response only carries {@code kills},
     * because that is what a player who has never won has. Passing that absent value straight into
     * {@link LeaderboardFormat#format(Number)} dereferences it inside {@code NumberUtils} and throws —
     * so the second assertion here is the mechanism, and it is written down because a future change
     * to {@code formatCells} that "simplified" the null check back out would otherwise look like a
     * tidy-up. A player with no value for a statistic is a blank cell; it is not a missing row, and it
     * is not the text "null".
     */
    @Test
    void rendersACriterionThePeriodMapDoesNotHoldAsABlankCell() {
        var statisticService = LeaderboardTestFixture.StubStatisticService.answeringRating(Map.of(
                1L, LeaderboardTestFixture.statisticDocument(FIRST, "kills", 42)));
        var provider = new PlayerStatisticsLeaderboardDataProvider(statisticService);
        var leaderboard = LeaderboardTestFixture.leaderboard(List.of(
                LeaderboardTestFixture.statisticColumn("kills", true),
                LeaderboardTestFixture.statisticColumn("wins", false)));

        List<LeaderboardEntry> entries = provider.loadEntries(leaderboard).join();

        assertEquals(List.of("42", ""), entries.get(0).cells(),
                "the present criterion must still render, and the absent one must render blank rather than "
                        + "\"null\" or taking the whole row down");
        assertThrows(NullPointerException.class, () -> LeaderboardFormat.SHORT_NUMBER.format(null),
                "formatting an absent value is what used to happen here, and NumberUtils dereferences it; if this "
                        + "ever stops throwing, the blank-cell check is no longer protecting anything");
    }

    /**
     * The targeted overload reads the cached document for each id it was given and keys the result by
     * that same id.
     *
     * <p>The cached document is the raw period data and carries no {@code _id} marker, so a provider
     * that recovered the id the same way the ranking pass does would read {@code null} there and drop
     * every self row the board had just worked out — a board that renders its own leaderboard blank
     * for exactly the players who ask for it. The ids are therefore asserted as the keys <em>and</em>
     * as the entries' own id.
     *
     * <p>The ranking fetch is asserted absent as well: this overload is reached with a player set
     * another column already established, and re-ranking to fill it in would both cost a top-rows
     * query per self request and answer with the wrong players.
     */
    @Test
    void keysTheTargetedResultByTheIdItWasGivenRatherThanByIdMarker() {
        var statisticService = LeaderboardTestFixture.StubStatisticService.answeringCached(Map.of(
                FIRST, LeaderboardTestFixture.document("kills", 42)));
        var provider = new PlayerStatisticsLeaderboardDataProvider(statisticService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(LeaderboardTestFixture.statisticColumn("kills", true)), 10, Map.of(FIRST, 4L));

        Map<UUID, LeaderboardEntry> entries = provider.loadEntries(leaderboard, List.of(FIRST, SECOND)).join();

        assertEquals(0, statisticService.ratingCalls(),
                "the targeted overload is given the players already on the board; re-ranking to rediscover them "
                        + "costs a top-rows query per self request and can only answer the wrong set");
        assertEquals(2, statisticService.cachedStatisticCalls(),
                "every requested player needs its own cached read, including the one that turns out to have none");
        assertEquals(List.of(FIRST), List.copyOf(entries.keySet()),
                "SECOND has no cached document at all, and the caller renders a blank cell for it rather than "
                        + "the row failing");
        assertEquals(FIRST, entries.get(FIRST).playerId(),
                "the cached document carries no _id marker, so the id has to come from the argument");
        assertEquals(List.of("42"), entries.get(FIRST).cells(),
                "the cached period data still renders through the column's format");
    }

    /**
     * The targeted overload reports the leaderboard's own ranks and keeps the requested order.
     *
     * <p>Both halves matter. The rank is read from {@code leaderboard.getPlayerRank} because this
     * provider has no statistic of its own to rank by, and it must not answer {@code 0} or invent a
     * place: {@code -1} is what the client reads as "no place", and a provider that returned a
     * non-negative placeholder would put unranked players on the board with a position.
     *
     * <p>The order is asserted separately from the ranks because the two are independent: an
     * implementation that put the entries in an unordered map would still report every rank
     * correctly.
     */
    @Test
    void copiesTheLeaderboardsRanksAndKeepsTheRequestedIdOrder() {
        var statisticService = LeaderboardTestFixture.StubStatisticService.answeringCached(Map.of(
                FIRST, LeaderboardTestFixture.document("kills", 42),
                SECOND, LeaderboardTestFixture.document("kills", 90)));
        var provider = new PlayerStatisticsLeaderboardDataProvider(statisticService);
        // Only SECOND is ranked, and the request deliberately asks for it second.
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(LeaderboardTestFixture.statisticColumn("kills", true)), 10, Map.of(SECOND, 1L));

        Map<UUID, LeaderboardEntry> entries =
                provider.loadEntries(leaderboard, List.of(SECOND, FIRST)).join();

        assertEquals(List.of(SECOND, FIRST), List.copyOf(entries.keySet()),
                "the result must stay in the order the ids were requested, whatever order the ranks were written in");
        assertEquals(1L, entries.get(SECOND).rank(),
                "a ranked player's place must be copied from the leaderboard, not rediscovered here");
        assertEquals(-1L, entries.get(FIRST).rank(),
                "a player the leaderboard does not rank must read as -1, never 0: the client reads that as \"no place\"");
    }
}