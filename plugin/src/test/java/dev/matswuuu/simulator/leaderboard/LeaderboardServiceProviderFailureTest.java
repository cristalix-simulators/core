package dev.matswuuu.simulator.leaderboard;

import dev.matswuuu.simulator.leaderboard.provider.LeaderboardDataProvider;
import dev.matswuuu.simulator.leaderboard.provider.LeaderboardEntry;
import dev.matswuuu.simulator.leaderboard.provider.PlayerDisplayNameLeaderboardDataProvider;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins that {@link LeaderboardService#loadEntries} contains every way one provider can fail, so a
 * board never loses another provider's cells over a provider that had nothing to say.
 *
 * <p>Three shapes, because they fail in three different places and each one has its own guard: a
 * provider that throws before it hands back a future, a provider whose future completes
 * exceptionally, and a provider that hands back no future at all. Only the first two were caught when
 * this was written - the containment sat around the {@code exceptionally} call rather than around the
 * provider - so the third produced a {@code NullPointerException} that escaped this method, aborted
 * {@code loadRemainingColumns} and failed the whole board cycle. That is the precise failure the
 * method's own Javadoc claims to prevent, and no test could see it because the method was unreachable:
 * reflection over {@link LeaderboardService} resolves
 * {@code updateSelfLeaderboards(org.bukkit.entity.Player)} and dies with {@code NoClassDefFoundError},
 * since only the server jar supplies {@code org.bukkit}.
 *
 * <p>Which is why {@link LeaderboardService#loadEntries} is package-private. Reaching the method by an
 * ordinary call from this package is the only route to it, and this class takes that route rather than
 * asserting the same thing about a hand-written reimplementation, which would pin nothing.
 */
class LeaderboardServiceProviderFailureTest {

    private static final UUID ON_THE_BOARD = UUID.fromString("00000000-0000-0000-0000-00000000b0a1");

    private static final LeaderboardDataProvider BROKEN = new AnsweringProvider("broken",
            () -> CompletableFuture.failedFuture(new IllegalStateException("statistic service is down")));
    private static final LeaderboardDataProvider SILENT = new AnsweringProvider("silent", () -> null);

    /**
     * A provider that answers no future at all is answered with no cells, and the providers beside it
     * still answer theirs.
     *
     * <p>The second half is the part that matters. Containing this failure by swallowing it is not enough
     * if the exception still escapes and unwinds the caller: {@code loadRemainingColumns} collects every
     * provider's future before it joins any of them, so an NPE thrown while collecting blanks the whole
     * board - the display name column and the statistics columns alike - for one provider that never
     * produced a cell in the first place. A stub that is isolated per provider and then asserted for its
     * own emptiness cannot see that; a second, healthy provider asked afterwards can, because its future
     * only ever gets created if the first call returned normally.
     */
    @Test
    void answersNoCellsForAProviderThatAnswersNoFutureAtAll() {
        LeaderboardService service = new LeaderboardService(LeaderboardTestFixture.emptyLeaderboardConfig());
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(LeaderboardTestFixture.displayNameColumn()), 10, Map.of(ON_THE_BOARD, 1L));
        var answering = new AnsweringProvider("answering", () -> CompletableFuture.completedFuture(Map.of(
                ON_THE_BOARD, new LeaderboardEntry(ON_THE_BOARD, 1L, List.of("Alice")))));

        CompletableFuture<Map<UUID, LeaderboardEntry>> silent =
                service.loadEntries(leaderboard, SILENT, List.of(ON_THE_BOARD));
        CompletableFuture<Map<UUID, LeaderboardEntry>> answered =
                service.loadEntries(leaderboard, answering, List.of(ON_THE_BOARD));

        assertFalse(silent.isCompletedExceptionally(),
                "a provider that returns no future is a provider with no cells, not a cycle failure: the "
                        + "NullPointerException that used to escape here aborted the whole board cycle and took every "
                        + "other provider's cells with it");
        assertEquals(Map.of(), silent.join(),
                "the service renders an empty cell per column for a provider that answered nothing, which is the "
                        + "same shape it renders for a player the provider has no entry for");
        assertEquals(List.of("Alice"), answered.join().get(ON_THE_BOARD).cells(),
                "the provider asked after the silent one must still answer: an NPE escaping the first call would "
                        + "stop this line from running at all");
    }

    /**
     * A provider that throws before handing back a future is reported and answered with no cells.
     *
     * <p>Kept as its own test rather than folded into the null case, because the two are caught by
     * different guards - one before a future exists, one inside it - and a containment written around
     * only the {@code exceptionally} call passes the asynchronous shapes while losing this one, at which
     * point the exception escapes before any future exists to hold it and the board cycle fails for every
     * column on the board rather than for this provider's.
     */
    @Test
    void answersNoCellsForAProviderThatThrowsBeforeHandingBackAFuture() {
        LeaderboardService service = new LeaderboardService(LeaderboardTestFixture.emptyLeaderboardConfig());
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(LeaderboardTestFixture.statisticColumn("kills", true)));
        var throwing = new AnsweringProvider("throwing", () -> {
            throw new IllegalStateException("cannot discover leaderboard players");
        });

        CompletableFuture<Map<UUID, LeaderboardEntry>> loaded =
                service.loadEntries(leaderboard, throwing, List.of(ON_THE_BOARD));

        assertFalse(loaded.isCompletedExceptionally(),
                "the returned future has to carry the answer the caller asked for, or the board cycle ends "
                        + "exceptionally and every other provider's cells stay unwritten");
        assertEquals(Map.of(), loaded.join(),
                "a provider that refuses to answer contributes no cells, which the assembler renders as blanks");
    }

    /**
     * A provider whose future completes exceptionally is answered with no cells rather than propagating.
     *
     * <p>The ordinary asynchronous failure, and the one the original containment was written for. Asserted
     * anyway because it is the shape the fix for its two neighbours must not have broken: a null guard
     * inserted by rewriting the return statement can easily drop the {@code exceptionally} that turns a
     * failed future into a logged, empty answer, and that regression is silent everywhere except here.
     */
    @Test
    void answersNoCellsForAProviderWhoseFutureFails() {
        LeaderboardService service = new LeaderboardService(LeaderboardTestFixture.emptyLeaderboardConfig());
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(LeaderboardTestFixture.statisticColumn("kills", true)));

        CompletableFuture<Map<UUID, LeaderboardEntry>> loaded =
                service.loadEntries(leaderboard, BROKEN, List.of(ON_THE_BOARD));

        assertTrue(loaded.isDone(),
                "a failed provider is contained rather than passed on, so the future is already complete by the "
                        + "time the caller joins it - nothing here may need to wait on a broken dependency");
        assertFalse(loaded.isCompletedExceptionally(),
                "a provider that fails contributes no cells instead of failing the cycle, which is what keeps one bad "
                        + "column from blanking every other column of the same board");
        assertEquals(Map.of(), loaded.join(),
                "an empty map and an absent one render identically, but an empty map is what the assembler can put in "
                        + "a provider-keyed lookup without a null check of its own");
    }

    /**
     * A provider whose answer the caller handed in wholesale.
     *
     * <p>Exists only to produce the three failure shapes above from one place. The key matters as much as
     * the answer: the service logs and looks providers up by key, so a stub sharing a key with a built-in
     * would test the wrong thing, and each of these keys is one that appears in no configuration.
     */
    private record AnsweringProvider(String key,
                                     Supplier<CompletableFuture<Map<UUID, LeaderboardEntry>>> answer)
            implements LeaderboardDataProvider {

        @Override
        public String getKey() {
            return key;
        }

        @Override
        public CompletableFuture<List<LeaderboardEntry>> loadEntries(Leaderboard leaderboard) {
            return CompletableFuture.completedFuture(List.of());
        }

        @Override
        public CompletableFuture<Map<UUID, LeaderboardEntry>> loadEntries(Leaderboard leaderboard,
                                                                        Collection<UUID> playerIds) {
            return answer.get();
        }
    }
}
