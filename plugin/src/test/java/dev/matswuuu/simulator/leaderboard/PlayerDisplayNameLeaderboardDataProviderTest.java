package dev.matswuuu.simulator.leaderboard;

import dev.matswuuu.simulator.leaderboard.provider.LeaderboardEntry;
import dev.matswuuu.simulator.leaderboard.provider.PlayerDisplayNameLeaderboardDataProvider;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins how {@link PlayerDisplayNameLeaderboardDataProvider} gets a name onto a player.
 *
 * <p>This provider serves the one column that is not a statistic, so every one of its answers is
 * about identity rather than value: which player a name belongs to, what happens when there is no
 * name, and what this provider must refuse to do. That last one is a design decision rather than an
 * accident — see {@link #refusesToDiscoverThePlayersOnABoard()}.
 *
 * <p>Names are produced by real {@code PermissionContext}s rather than by strings the stub hands
 * back, because {@code toDisplayName()} prefixes the username with the player's group prefix. A test
 * asserting against the bare username would not notice a provider rendering the wrong player if the
 * stub had normalised the prefix away, and it would not notice a provider dropping the prefix.
 */
class PlayerDisplayNameLeaderboardDataProviderTest {

    private static final UUID ALICE = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final UUID BOB = UUID.fromString("00000000-0000-0000-0000-0000000000b0");
    private static final UUID CAROL = UUID.fromString("00000000-0000-0000-0000-0000000000c3");

    /**
     * This provider cannot answer the ranking overload, and must say so instead of answering badly.
     *
     * <p>Two wrong answers are available and both are worse than an exception. Returning no rows
     * renders the board blank and reads as "nobody has played yet", which looks like a data problem
     * and gets investigated as one. Returning rows in whatever order the permission service happens
     * to answer puts a non-ranking column in charge of the board's row order, so the ranking column
     * stops ranking and nothing reports it.
     */
    @Test
    void refusesToDiscoverThePlayersOnABoard() {
        var permissionService = LeaderboardTestFixture.StubPermissionService.servingNames(Map.of());
        var provider = new PlayerDisplayNameLeaderboardDataProvider(permissionService);
        var leaderboard = LeaderboardTestFixture.leaderboard(List.of(LeaderboardTestFixture.displayNameColumn()));

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> provider.loadEntries(leaderboard),
                "a provider with no statistic to order players by and no player set to start from must not answer "
                        + "the ranking overload: an empty board reads as \"nobody has played\", and an arbitrary "
                        + "order quietly lets a non-ranking column decide the board's row order");

        assertTrue(thrown.getMessage().contains(PlayerDisplayNameLeaderboardDataProvider.KEY),
                "the failure has to name the provider that refused, or a config with three columns on three "
                        + "providers cannot be debugged: " + thrown.getMessage());
        assertTrue(thrown.getMessage().contains(leaderboard.getBoard().getKey()),
                "the failure has to name the board, or one bad configuration is indistinguishable from the same "
                        + "configuration on every other board: " + thrown.getMessage());
    }

    /**
     * Names are resolved one player at a time and keyed by the id they were asked for, so an
     * unordered batch answer cannot swap them.
     *
     * <p>The stub answers {@code getPermissionContextList} in reverse input order, which is a legal
     * answer for an overload that documents no ordering. That is what makes this test bite: a
     * provider that zipped the batch answer positionally onto the requested ids would produce three
     * entries whose keys are right and whose cells are wrong — the most expensive kind of leaderboard
     * bug, because nothing about the output shape says "wrong" and every player sees a real name on
     * their row.
     *
     * <p>So the batch call count is asserted at zero rather than merely small, and each cell is
     * asserted against the name that player was configured with.
     */
    @Test
    void resolvesEachPlayerIndividuallySoAnUnorderedBatchAnswerCannotSwapNames() {
        var permissionService = LeaderboardTestFixture.StubPermissionService.servingNames(
                Map.of(ALICE, "Alice", BOB, "Bob", CAROL, "Carol"));
        var provider = new PlayerDisplayNameLeaderboardDataProvider(permissionService);
        var leaderboard = LeaderboardTestFixture.leaderboard(
                List.of(LeaderboardTestFixture.displayNameColumn()), 10, Map.of(BOB, 2L));

        Map<UUID, LeaderboardEntry> entries =
                provider.loadEntries(leaderboard, List.of(ALICE, BOB, CAROL)).join();

        assertEquals(0, permissionService.batchCalls(),
                "the batch overload documents no ordering relative to its input, and its answer in this stub is "
                        + "reversed, so zipping it positionally would put every name on the wrong player");
        assertEquals(3, permissionService.perPlayerCalls(),
                "one resolution per requested player, because the id is the only thing that ties a name to a row");
        assertEquals(List.of(ALICE, BOB, CAROL), List.copyOf(entries.keySet()),
                "the result must stay in the order the ids were requested");
        assertEquals(List.of(LeaderboardTestFixture.displayNameOf("Alice")), entries.get(ALICE).cells(),
                "ALICE's cell must be Alice's name, not the name that answered first");
        assertEquals(List.of(LeaderboardTestFixture.displayNameOf("Bob")), entries.get(BOB).cells(),
                "BOB's cell must be Bob's name: with a reversed batch answer a positional zip lands Carol's name here");
        assertEquals(List.of(LeaderboardTestFixture.displayNameOf("Carol")), entries.get(CAROL).cells(),
                "CAROL's cell must be Carol's name");
        assertEquals(2L, entries.get(BOB).rank(),
                "the rank is copied from the leaderboard, because this provider has no statistic to rank by");
        assertEquals(-1L, entries.get(ALICE).rank(),
                "an unranked player reads as -1, which the client shows as no place at all");
    }

    /**
     * A player the permission service has no context for gets a blank cell, and both shapes of "no
     * context" are covered.
     *
     * <p>A service can answer two quite different things for a player it has not loaded: no future at
     * all, or a future that completes with nothing. They are separate null checks in
     * {@code resolveDisplayName}, and a provider that guards only one of them throws while the board
     * is being assembled — which is worse than an empty cell, because the throw takes every other
     * row down with it and blanks the whole board for one missing player.
     *
     * <p>Neither stub answers anything, so a row that rendered a name here would have to be inventing
     * one; the assertion is that the row still exists and is blank, rather than absent.
     */
    @Test
    void rendersAnEmptyCellWhenNoContextIsAvailable() {
        var provider = new PlayerDisplayNameLeaderboardDataProvider(
                LeaderboardTestFixture.StubPermissionService.answeringNoFuture());
        var leaderboard = LeaderboardTestFixture.leaderboard(List.of(LeaderboardTestFixture.displayNameColumn()));

        Map<UUID, LeaderboardEntry> noFuture =
                provider.loadEntries(leaderboard, List.of(ALICE, BOB)).join();

        var nullContextProvider = new PlayerDisplayNameLeaderboardDataProvider(
                LeaderboardTestFixture.StubPermissionService.answeringNullContexts());

        Map<UUID, LeaderboardEntry> nullContext =
                nullContextProvider.loadEntries(leaderboard, List.of(ALICE, BOB)).join();

        assertEquals(List.of(""), noFuture.get(ALICE).cells(),
                "a service that hands back no future must blank the cell, not throw and take every other row with it");
        assertEquals(List.of(""), noFuture.get(BOB).cells(),
                "every unresolvable player is blanked the same way, so one missing player cannot decide the shape "
                        + "of the whole row");
        assertEquals(List.of(""), nullContext.get(ALICE).cells(),
                "a future that completes with no context is the same case one step later, and needs its own guard");
        assertEquals(List.of(""), nullContext.get(BOB).cells(),
                "the row must still be produced under the requested id, so the service can render a blank cell itself");
    }
}