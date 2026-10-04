package dev.matswuuu.simulator.leaderboard;

import dev.matswuuu.simulator.leaderboard.provider.LeaderboardEntry;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Pins which of two rows for one player survives {@link LeaderboardService#rankEntries(List)}, and why
 * the rule exists at all.
 *
 * <p>A duplicate player id cannot come out of the built-in statistics provider - the statistic service
 * stores one document per player and per sub-server, so the ranking response has one row per player by
 * construction. The provider interface is public though, and nothing in the response contract forbids a
 * provider from answering a player twice. The alternative to a rule is not "keep both": collecting two
 * rows for one player into a rank map throws {@code IllegalStateException: Duplicate key} inside
 * {@code thenCompose}, which means the board is never written again while its self content keeps serving
 * the ranks of the last successful pass - a board that looks alive and never changes.
 *
 * <p>So the rule is "best rank wins", applied the same way in the rank map and here, and this test exists
 * because the two used to disagree: the rank map kept the lower rank while this kept whichever row came
 * last, so a provider answering the worse row second produced a rank and a row of cells that belonged to
 * different passes.
 *
 * <p>The map is reachable only because {@code rankEntries} is package-private; reflecting over
 * {@link LeaderboardService} resolves {@code updateSelfLeaderboards(org.bukkit.entity.Player)} and dies
 * with {@code NoClassDefFoundError}. The rank map itself is built inside {@code updateLeaderboard}, which
 * needs a Wada board and a Bukkit player, and is therefore not covered here.
 */
class LeaderboardServiceRankEntriesTest {

    private static final UUID DUPLICATED = UUID.fromString("00000000-0000-0000-0000-00000000d001");
    private static final UUID SECOND = UUID.fromString("00000000-0000-0000-0000-00000000d002");

    /**
     * Two rows for one player collapse to the better of the two, whichever order they arrived in.
     *
     * <p>Both orders are asserted, because "keeps the lower rank" and "keeps the last row" disagree only
     * in one of them: fed the better row second, a last-wins implementation produces exactly the map a
     * correct implementation produces here, and a test that only used this order would pin the defect.
     *
     * <p>The surviving entry is compared by identity rather than by rank, because the row that carries
     * the cells is part of the answer: keeping the lower rank while rendering the other row's cells would
     * publish a number belonging to a different pass under the better rank.
     */
    @Test
    void keepsTheBetterRankedRowForADuplicatePlayerWhicheverOrderItArrivesIn() {
        LeaderboardService service = new LeaderboardService(LeaderboardTestFixture.emptyLeaderboardConfig());
        var better = new LeaderboardEntry(DUPLICATED, 2L, List.of("120"));
        var worse = new LeaderboardEntry(DUPLICATED, 9L, List.of("7"));

        Map<UUID, LeaderboardEntry> worseLast = service.rankEntries(List.of(better, worse));
        Map<UUID, LeaderboardEntry> betterLast = service.rankEntries(List.of(worse, better));

        assertEquals(1, worseLast.size(),
                "two rows for one player are one row on the board: keeping both would put the same player on it twice");
        assertSame(better, worseLast.get(DUPLICATED),
                "the better-ranked row has to survive even when it arrives first, which is the order a provider that "
                        + "keeps the last row would get wrong");
        assertSame(better, betterLast.get(DUPLICATED),
                "and it has to survive when it arrives second too - the order a last-wins implementation gets right by "
                        + "accident, which is why one order alone would not pin this rule");
    }

    /**
     * A player with exactly one row keeps that row, and everyone else keeps theirs.
     *
     * <p>The control for the case above, and the one that would catch a merge rule written as "the entry
     * with the smaller rank wins" applied to the wrong field - {@code cells().size()}, say, or the map
     * being keyed by rank. Both would drop or replace a row that had no competitor at all, on a board
     * where no player is ever duplicated.
     */
    @Test
    void keepsEveryPlayersOnlyRow() {
        LeaderboardService service = new LeaderboardService(LeaderboardTestFixture.emptyLeaderboardConfig());
        var first = new LeaderboardEntry(DUPLICATED, 1L, List.of("120", "7"));
        var second = new LeaderboardEntry(SECOND, 2L, List.of("90", "3"));

        Map<UUID, LeaderboardEntry> entries = service.rankEntries(List.of(first, second));

        assertEquals(2, entries.size(),
                "a ranking response names one row per player, so the ordinary case has to survive the duplicate "
                        + "handling untouched");
        assertSame(first, entries.get(DUPLICATED),
                "a row with no competitor must be the row that gets rendered, cells included");
        assertSame(second, entries.get(SECOND),
                "the same for every other player: a merge function that compared the wrong thing would quietly "
                        + "reorder or drop rows on a board where nothing is duplicated");
    }
}
