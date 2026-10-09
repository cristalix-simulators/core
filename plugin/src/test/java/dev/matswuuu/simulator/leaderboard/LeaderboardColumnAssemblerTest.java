package dev.matswuuu.simulator.leaderboard;

import dev.matswuuu.simulator.leaderboard.config.LeaderboardColumnDefinition;
import dev.matswuuu.simulator.leaderboard.provider.LeaderboardDataProvider;
import dev.matswuuu.simulator.leaderboard.provider.LeaderboardEntry;
import dev.matswuuu.simulator.leaderboard.provider.PlayerDisplayNameLeaderboardDataProvider;
import dev.matswuuu.simulator.leaderboard.provider.PlayerLeaderboardDataProvider;
import dev.matswuuu.simulator.leaderboard.provider.PlayerResourceLeaderboardDataProvider;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

/**
 * Pins how {@link LeaderboardColumnAssembler} maps each declared column onto the right cell of the
 * right provider's entry.
 *
 * <p>This is the rule that the whole per-column refactor rests on, and the failure it guards against
 * is unusually quiet. A provider's {@code cells} are aligned to <em>the columns that provider
 * serves</em>, not to all of them, so a board whose providers split the columns unevenly needs each
 * column mapped back to its own index. Get that index wrong and the row still has exactly as many
 * cells as the board has columns — the client raises nothing, because Wada serialises board rows
 * flat and row-major with no per-row column count — and every column after the mistake simply shows
 * the neighbouring provider's value. A length assertion cannot see it, which is why every test here
 * asserts the whole row cell by cell.
 */
class LeaderboardColumnAssemblerTest {

    private static final String STATISTICS = "player_statistics";
    private static final String PLAYER = "player";

    private static final UUID ON_THE_BOARD = UUID.fromString("00000000-0000-0000-0000-00000000b0a1");
    private static final UUID NOT_ON_THE_BOARD = UUID.fromString("00000000-0000-0000-0000-00000000b0a2");

    /**
     * Three columns where the providers split them unevenly: the statistics provider serves columns 0
     * and 2, the display name provider serves column 1 alone.
     *
     * <p>That is the whole point of the case. With one provider per column, or with every column on
     * one provider, the index of a column is trivially equal to the index of the cell, so an
     * implementation that forgot to remap anything would still be right. Here the statistics
     * provider's second cell belongs in position 2, and a provider that zipped the cells in the order
     * the columns were declared would render {@code 120 / Alice / 120} instead.
     */
    @Test
    void rendersOneCellPerDeclaredColumnWhenProvidersSplitThemUnevenly() {
        List<LeaderboardColumnDefinition> columns = unevenColumns();
        Map<String, LeaderboardDataProvider> providers = Map.of(
                STATISTICS, new LeaderboardTestFixture.FixedProvider(STATISTICS),
                PLAYER, new LeaderboardTestFixture.FixedProvider(PLAYER));
        Map<String, Map<UUID, LeaderboardEntry>> entriesByProvider = Map.of(
                STATISTICS, Map.of(ON_THE_BOARD,
                        new LeaderboardEntry(ON_THE_BOARD, 1L, List.of("120", "7"))),
                PLAYER, Map.of(ON_THE_BOARD,
                        new LeaderboardEntry(ON_THE_BOARD, 1L, List.of("Alice"))));

        String[] row = assemble(columns, providers, entriesByProvider, ON_THE_BOARD);

        assertArrayEquals(new String[]{"120", "Alice", "7"}, row,
                "the statistics provider serves columns 0 and 2, so its SECOND cell belongs in position 2; a row "
                        + "built by zipping cells in column declaration order reads 120 / Alice / 120 and still has "
                        + "the right number of cells");
    }

    /**
     * A provider that has no entry for a player blanks only its own columns.
     *
     * <p>Built with the same uneven layout as the case above, so that a blank is provably local. An
     * implementation that gave up on the row — returning an empty array, or substituting blanks for
     * the other provider's cells as well — produces a row of the right length here too.
     */
    @Test
    void rendersAnEmptyCellOnlyInTheColumnsOfAProviderThatHasNoEntry() {
        List<LeaderboardColumnDefinition> columns = unevenColumns();
        Map<String, LeaderboardDataProvider> providers = Map.of(
                STATISTICS, new LeaderboardTestFixture.FixedProvider(STATISTICS),
                PLAYER, new LeaderboardTestFixture.FixedProvider(PLAYER));
        Map<String, Map<UUID, LeaderboardEntry>> entriesByProvider = Map.of(
                STATISTICS, Map.of(ON_THE_BOARD,
                        new LeaderboardEntry(ON_THE_BOARD, 1L, List.of("120", "7"))),
                PLAYER, Map.of());

        String[] row = assemble(columns, providers, entriesByProvider, ON_THE_BOARD);

        assertArrayEquals(new String[]{"120", "", "7"}, row,
                "one provider having no entry for the player must blank only the column it serves; blanking the "
                        + "statistics cells too would hide a row the board can still render");
    }

    /**
     * Two columns configured identically are still two cells, and each keeps its own value.
     *
     * <p>The first two assertions are the setup, and they are what make the third one meaningful: the
     * columns are {@code equals} to each other by {@code LeaderboardColumnDefinition}'s generated
     * equals, and they are still distinct instances. A column index map keyed by equality therefore
     * stores one entry for the pair — the later column wins — and the row comes out
     * {@code second / second} instead of {@code first / second}, with the first cell silently showing
     * the second column's value.
     *
     * <p>Nothing about that is visible in a cell count, which is why {@link LeaderboardColumnAssembler}
     * keys that map by identity.
     */
    @Test
    void keepsTwoIdenticallyConfiguredColumnsAsTwoDistinctCells() {
        List<LeaderboardColumnDefinition> columns = List.of(
                LeaderboardTestFixture.statisticColumn("kills", true),
                LeaderboardTestFixture.statisticColumn("kills", true));
        Map<String, LeaderboardDataProvider> providers = Map.of(
                STATISTICS, new LeaderboardTestFixture.FixedProvider(STATISTICS));
        Map<String, Map<UUID, LeaderboardEntry>> entriesByProvider = Map.of(
                STATISTICS, Map.of(ON_THE_BOARD,
                        new LeaderboardEntry(ON_THE_BOARD, 1L, List.of("first", "second"))));

        assertEquals(columns.get(0), columns.get(1),
                "this test is only about EQUAL columns: if the setup stopped being equal it would prove nothing");
        assertNotSame(columns.get(0), columns.get(1),
                "the two cells exist because these are two declared columns, which means two instances");

        String[] row = assemble(columns, providers, entriesByProvider, ON_THE_BOARD);

        assertArrayEquals(new String[]{"first", "second"}, row,
                "indexing columns by equality collapses the pair into one index and renders the second cell twice");
    }

    /**
     * A provider that returns fewer cells than it serves columns leaves the rest blank rather than
     * throwing or writing past the end of the row.
     *
     * <p>The assertion also pins that the surviving cell stays at its own index: a defensive
     * implementation that dropped the short entry entirely would produce an all-blank row here and
     * still have the right number of cells.
     */
    @Test
    void blanksACellTheProviderNeverFilled() {
        List<LeaderboardColumnDefinition> columns = List.of(
                LeaderboardTestFixture.statisticColumn("kills", true),
                LeaderboardTestFixture.statisticColumn("wins", false));
        Map<String, LeaderboardDataProvider> providers = Map.of(
                STATISTICS, new LeaderboardTestFixture.FixedProvider(STATISTICS));
        Map<String, Map<UUID, LeaderboardEntry>> entriesByProvider = Map.of(
                STATISTICS, Map.of(ON_THE_BOARD,
                        new LeaderboardEntry(ON_THE_BOARD, 1L, List.of("42"))));

        String[] row = assemble(columns, providers, entriesByProvider, ON_THE_BOARD);

        assertArrayEquals(new String[]{"42", ""}, row,
                "a provider that filled only the first of its two columns must leave the second blank instead of "
                        + "truncating the row, which the client would read as a short row");
    }

    /**
     * A cell the provider filled with {@code null} renders blank.
     *
     * <p>Wada serialises every cell as a string, so a {@code null} would reach the client as a null
     * rather than as a blank line — and there is nothing on the client that can tell the difference
     * between "no value" and "the row is broken". Blank is the only rendering the transport can carry.
     */
    @Test
    void blanksACellTheProviderFilledWithNull() {
        List<LeaderboardColumnDefinition> columns = List.of(
                LeaderboardTestFixture.statisticColumn("kills", true),
                LeaderboardTestFixture.statisticColumn("wins", false));
        Map<String, LeaderboardDataProvider> providers = Map.of(
                STATISTICS, new LeaderboardTestFixture.FixedProvider(STATISTICS));
        Map<String, Map<UUID, LeaderboardEntry>> entriesByProvider = Map.of(
                STATISTICS, Map.of(ON_THE_BOARD,
                        new LeaderboardEntry(ON_THE_BOARD, 1L, Arrays.asList("42", null))));

        String[] row = assemble(columns, providers, entriesByProvider, ON_THE_BOARD);

        assertArrayEquals(new String[]{"42", ""}, row,
                "a null cell must reach the client as a blank line, since the board serialises each cell as a string");
    }

    /**
     * A provider serving non-adjacent columns keeps its cells at their own two positions.
     *
     * <p>A four-column layout, which the three-column cases above cannot produce: the display name
     * provider serves columns 0 and 3 with a statistics provider's two columns wedged between them,
     * so no prefix of the row is a whole number of providers' cells. An index map built from "where
     * the column sits in the row" instead of "where it sits in its own provider's cells" is wrong
     * everywhere past column 0.
     *
     * <p>The two display name columns are also {@code equals} to each other, which puts the identity
     * trap from {@link #keepsTwoIdenticallyConfiguredColumnsAsTwoDistinctCells()} at a second
     * position: the display name provider's SECOND cell belongs in position 3.
     */
    @Test
    void keepsNonAdjacentColumnsOfOneProviderAtTheirOwnPositions() {
        List<LeaderboardColumnDefinition> columns = List.of(
                LeaderboardTestFixture.displayNameColumn(),
                LeaderboardTestFixture.statisticColumn("kills", true),
                LeaderboardTestFixture.statisticColumn("wins", false),
                LeaderboardTestFixture.displayNameColumn());
        Map<String, LeaderboardDataProvider> providers = Map.of(
                PLAYER, new LeaderboardTestFixture.FixedProvider(PLAYER),
                STATISTICS, new LeaderboardTestFixture.FixedProvider(STATISTICS));
        Map<String, Map<UUID, LeaderboardEntry>> entriesByProvider = Map.of(
                PLAYER, Map.of(ON_THE_BOARD,
                        new LeaderboardEntry(ON_THE_BOARD, 1L, List.of("Alice", "Carol"))),
                STATISTICS, Map.of(ON_THE_BOARD,
                        new LeaderboardEntry(ON_THE_BOARD, 1L, List.of("120", "7"))));

        String[] row = assemble(columns, providers, entriesByProvider, ON_THE_BOARD);

        assertArrayEquals(new String[]{"Alice", "120", "7", "Carol"}, row,
                "the display name provider serves columns 0 and 3 and the statistics provider columns 1 and 2, so "
                        + "the display name provider's second cell belongs in position 3 and not position 2");
    }

    /**
     * The same four-column layout, assembled from what the <em>real</em> display name provider
     * actually produces rather than from hand-written cells.
     *
     * <p>This is the case {@link #keepsNonAdjacentColumnsOfOneProviderAtTheirOwnPositions()} cannot
     * see, and it is why that test passed while the board was broken: {@code FixedProvider} is handed
     * its cells by the test, so it always has exactly as many as the layout needs and the layout rule
     * is exercised with a perfectly well-behaved provider. The production provider emits a single cell
     * per player no matter how many display name columns it serves, so the second column resolved to
     * index 1, found one cell, and rendered blank — a permanently empty column with the right row
     * length, which is the failure mode this class exists to catch.
     *
     * <p>The display name cells are not fabricated here - the entry under assertion is the one
     * {@link PlayerDisplayNameLeaderboardDataProvider} built - and the cell count is asserted on its
     * own too, so a provider that regressed to one cell says so plainly instead of through a blank
     * somewhere in the row.
     */
    @Test
    void fillsEveryDisplayNameColumnWithTheCellsTheRealProviderProduces() {
        List<LeaderboardColumnDefinition> columns = List.of(
                LeaderboardTestFixture.displayNameColumn(),
                LeaderboardTestFixture.statisticColumn("kills", true),
                LeaderboardTestFixture.statisticColumn("wins", false),
                LeaderboardTestFixture.displayNameColumn());
        var displayNameProvider = new PlayerDisplayNameLeaderboardDataProvider(
                LeaderboardTestFixture.StubPermissionService.servingNames(Map.of(ON_THE_BOARD, "Alice")));
        Map<String, LeaderboardDataProvider> providers = Map.of(
                PLAYER, displayNameProvider,
                STATISTICS, new LeaderboardTestFixture.FixedProvider(STATISTICS));
        var leaderboard = LeaderboardTestFixture.leaderboard(columns, 10, Map.of(ON_THE_BOARD, 1L));

        Map<UUID, LeaderboardEntry> displayNameEntries =
                displayNameProvider.loadEntries(leaderboard, List.of(ON_THE_BOARD)).join();
        Map<String, Map<UUID, LeaderboardEntry>> entriesByProvider = Map.of(
                PLAYER, displayNameEntries,
                STATISTICS, Map.of(ON_THE_BOARD,
                        new LeaderboardEntry(ON_THE_BOARD, 1L, List.of("120", "7"))));

        assertEquals(2, displayNameEntries.get(ON_THE_BOARD).cells().size(),
                "a provider's cell count must equal the number of columns it serves: the assembler indexes the k-th "
                        + "served column into cell k, so one cell for two columns leaves the second one permanently "
                        + "blank and no server-side check can see it");

        String[] row = assemble(columns, providers, entriesByProvider, ON_THE_BOARD);

        assertArrayEquals(new String[]{LeaderboardTestFixture.displayNameOf("Alice"), "120", "7",
                LeaderboardTestFixture.displayNameOf("Alice")}, row,
                "the display name provider serves columns 0 and 3, so BOTH of its cells must be the name; a provider "
                        + "answering a single cell still yields a four-cell row, which is why the cells are asserted "
                        + "one by one rather than by count");
    }

    /**
     * A player no provider has an entry for gets a full row of blanks — the shape a board needs to
     * write that row at all.
     *
     * <p>A row of blanks is only safe because Wada serialises rows flat: it cannot be told "this row
     * has no cells", so the cells have to be there. Asserting the length alongside the contents is
     * what makes an implementation that returns an empty array fail, rather than one that returns
     * the right blanks.
     */
    @Test
    void rendersAFullRowOfBlanksForAPlayerNoProviderKnows() {
        List<LeaderboardColumnDefinition> columns = unevenColumns();
        Map<String, LeaderboardDataProvider> providers = Map.of(
                STATISTICS, new LeaderboardTestFixture.FixedProvider(STATISTICS),
                PLAYER, new LeaderboardTestFixture.FixedProvider(PLAYER));
        Map<String, Map<UUID, LeaderboardEntry>> entriesByProvider = Map.of(
                STATISTICS, Map.of(ON_THE_BOARD,
                        new LeaderboardEntry(ON_THE_BOARD, 1L, List.of("120", "7"))),
                PLAYER, Map.of(ON_THE_BOARD,
                        new LeaderboardEntry(ON_THE_BOARD, 1L, List.of("Alice"))));

        String[] row = assemble(columns, providers, entriesByProvider, NOT_ON_THE_BOARD);

        assertEquals(columns.size(), row.length,
                "Wada serialises rows flat and carries no per-row column count, so a missing cell is read as a "
                        + "shift: the row must always be exactly as long as the column list");
        assertArrayEquals(new String[]{"", "", ""}, row,
                "a player neither provider returned must still get a renderable row");
    }

    /**
     * The same layout, assembled from what the <em>real</em> resource provider produces rather than from
     * hand-written cells.
     *
     * <p>This is the case {@link #fillsEveryDisplayNameColumnWithTheCellsTheRealProviderProduces()} exists
     * for, repeated for the newest provider: {@code FixedProvider} is handed its cells by the test, so it
     * always has exactly as many as the layout needs and the layout rule is only ever exercised with a
     * perfectly well-behaved provider. A resource board is also the layout where a miscount is most
     * plausible — two columns naming two resources is the ordinary shape, not an exotic one — so the cells
     * here come from a real {@link PlayerResourceLeaderboardDataProvider} reading real documents.
     *
     * <p>The resource is deliberately stored <em>last</em>, behind two others, because an assembler test
     * that used a document with it first would pass for a provider that read the array positionally.
     */
    @Test
    void fillsEveryResourceColumnWithTheCellsTheRealProviderProduces() {
        List<LeaderboardColumnDefinition> columns = List.of(
                LeaderboardTestFixture.displayNameColumn(),
                PlayerLeaderboardTestFixture.resourceColumn("money", true),
                LeaderboardTestFixture.statisticColumn("kills", false),
                PlayerLeaderboardTestFixture.resourceColumn("gem", false));
        var resourceProvider = new PlayerResourceLeaderboardDataProvider(
                PlayerLeaderboardTestFixture.answeringFind(List.of(
                        PlayerLeaderboardTestFixture.playerDocumentWithResources(ON_THE_BOARD, List.of(
                                PlayerLeaderboardTestFixture.resourceElement("xp", 9, 9),
                                PlayerLeaderboardTestFixture.resourceElement("gem", 1, 2),
                                PlayerLeaderboardTestFixture.resourceElement("money", 1, 18))))));
        var leaderboard = LeaderboardTestFixture.leaderboard(columns, 10, Map.of(ON_THE_BOARD, 1L));

        List<LeaderboardEntry> entries = resourceProvider.loadEntries(leaderboard).join();

        assertEquals(2, entries.get(0).cells().size(),
                "a provider's cell count must equal the number of columns it serves: the assembler indexes the k-th "
                        + "served column into cell k, so one cell for two columns leaves the second one permanently "
                        + "blank and no server-side check can see it");
        assertEquals(List.of("1000000000000000000", "100"), entries.get(0).cells(),
                "the two served columns name two resources stored at two different indices, so filling both cells "
                        + "from one of them would be caught here and not by a cell-count assertion");

        Map<String, LeaderboardDataProvider> providers = Map.of(
                "player_resource", resourceProvider,
                PLAYER, new LeaderboardTestFixture.FixedProvider(PLAYER),
                STATISTICS, new LeaderboardTestFixture.FixedProvider(STATISTICS));
        Map<String, Map<UUID, LeaderboardEntry>> entriesByProvider = Map.of(
                "player_resource", Map.of(ON_THE_BOARD, entries.get(0)),
                PLAYER, Map.of(ON_THE_BOARD,
                        new LeaderboardEntry(ON_THE_BOARD, 1L, List.of("Alice"))),
                STATISTICS, Map.of(ON_THE_BOARD,
                        new LeaderboardEntry(ON_THE_BOARD, 1L, List.of("120"))));

        assertArrayEquals(new String[]{"Alice", "1000000000000000000", "120", "100"},
                assemble(columns, providers, entriesByProvider, ON_THE_BOARD),
                "the resource provider serves columns 1 and 3, so its SECOND cell belongs in position 3 and not "
                        + "position 2 — zipping cells in column declaration order reads Alice / 1E18 / 120 / 1E18 "
                        + "and still has the right number of cells");
    }

    /**
     * The same, for the {@code bigNumber} columns of the real player-document provider.
     *
     * <p>Worth pinning separately from the resource case because the two providers declare their columns
     * differently — a path plus a flag against a resource name — and both land in this assembler's index
     * map. A {@code bigNumber} column and a plain one reading the same path are two cells here, which is the
     * only place that distinction is observable: the flag changes what the provider renders, not how many
     * cells it renders, and a provider counting by distinct path would emit one cell for both and leave the
     * second permanently blank.
     */
    @Test
    void fillsEveryPlayerDocumentColumnWithTheCellsTheRealBigNumberProviderProduces() {
        List<LeaderboardColumnDefinition> columns = List.of(
                LeaderboardTestFixture.displayNameColumn(),
                PlayerLeaderboardTestFixture.playerBigNumberColumn("lootBoxStore.money.value", true),
                PlayerLeaderboardTestFixture.playerDocumentColumn("rebirthStore.rebirthPoints", false));
        var documentProvider = new PlayerLeaderboardDataProvider(PlayerLeaderboardTestFixture.answeringFind(
                List.of(PlayerLeaderboardTestFixture.playerDocument(ON_THE_BOARD,
                        "lootBoxStore", Map.of("money", Map.of("value",
                                PlayerLeaderboardTestFixture.bigNumber(1, 18))),
                        "rebirthStore", Map.of("rebirthPoints", 1200)))));
        var leaderboard = LeaderboardTestFixture.leaderboard(columns, 10, Map.of(ON_THE_BOARD, 1L));

        List<LeaderboardEntry> entries = documentProvider.loadEntries(leaderboard).join();

        assertEquals(2, entries.get(0).cells().size(),
                "a bigNumber column and a plain column are two served columns and therefore two cells, whatever "
                        + "the paths they read happen to be");
        assertEquals(List.of("1000000000000000000", "1200"), entries.get(0).cells(),
                "the composed BigNumber and the plain number both have to reach their own column, one segment "
                        + "walk apart and in different shapes");

        Map<String, LeaderboardDataProvider> providers = Map.of(
                "player_document", documentProvider,
                PLAYER, new LeaderboardTestFixture.FixedProvider(PLAYER));
        Map<String, Map<UUID, LeaderboardEntry>> entriesByProvider = Map.of(
                "player_document", Map.of(ON_THE_BOARD, entries.get(0)),
                PLAYER, Map.of(ON_THE_BOARD,
                        new LeaderboardEntry(ON_THE_BOARD, 1L, List.of("Alice"))));

        assertArrayEquals(new String[]{"Alice", "1000000000000000000", "1200"},
                assemble(columns, providers, entriesByProvider, ON_THE_BOARD),
                "the document provider serves columns 1 and 2, so its cells land there and the display name column "
                        + "keeps position 0 — the same rule the FixedProvider cases above exercise, with a "
                        + "provider that computes its own cells");
    }

    /**
     * Both providers that rank in Java, on one board each, with the order each of them decided for itself.
     *
     * <p>The two single-player cases above cannot see whose decision a board's order is: with one row there
     * is no order to be wrong about. So both ranking providers get a two-player board here, each handed its
     * rows in the order a mantissa-first comparison would produce — {@code 9E17} before {@code 1E18} — and
     * the rows are then assembled per player, which is the thing the client actually reads.
     *
     * <p>Both providers share one BigNumber ranking, so this is also where that is observable rather than
     * merely asserted: the same two stored pairs reach the same order through a path-based column and
     * through a named resource, and two separate comparison rules would be free to disagree about which of
     * them is right. The assertions are per player rather than on the entry list, because the assembler
     * keys rows by id — an entry list in the right order but attached to the wrong ids would render, and
     * would show every player somebody else's number.
     */
    @Test
    void assemblesEachRowOfBothJavaRankedProvidersFromTheOrderTheirRankingDecided() {
        UUID poorer = UUID.fromString("00000000-0000-0000-0000-00000000c0a1");
        UUID richer = UUID.fromString("00000000-0000-0000-0000-00000000c0a2");

        List<LeaderboardColumnDefinition> documentColumns = List.of(
                LeaderboardTestFixture.displayNameColumn(),
                PlayerLeaderboardTestFixture.playerBigNumberColumn("lootBoxStore.money.value", true),
                PlayerLeaderboardTestFixture.playerDocumentColumn("rebirthStore.rebirthPoints", false));
        List<LeaderboardColumnDefinition> resourceColumns = List.of(
                LeaderboardTestFixture.displayNameColumn(),
                PlayerLeaderboardTestFixture.resourceColumn("money", true),
                PlayerLeaderboardTestFixture.resourceColumn("gem", false));
        var documentProvider = new PlayerLeaderboardDataProvider(PlayerLeaderboardTestFixture.answeringFind(
                List.of(PlayerLeaderboardTestFixture.playerDocument(poorer,
                                "lootBoxStore", Map.of("money", Map.of("value",
                                        PlayerLeaderboardTestFixture.bigNumber(9, 17))),
                                "rebirthStore", Map.of("rebirthPoints", 900)),
                        PlayerLeaderboardTestFixture.playerDocument(richer,
                                "lootBoxStore", Map.of("money", Map.of("value",
                                        PlayerLeaderboardTestFixture.bigNumber(1, 18))),
                                "rebirthStore", Map.of("rebirthPoints", 1200)))));
        var resourceProvider = new PlayerResourceLeaderboardDataProvider(
                PlayerLeaderboardTestFixture.answeringFind(List.of(
                        PlayerLeaderboardTestFixture.playerDocumentWithResources(poorer, List.of(
                                PlayerLeaderboardTestFixture.resourceElement("gem", 1, 2),
                                PlayerLeaderboardTestFixture.resourceElement("money", 9, 17))),
                        PlayerLeaderboardTestFixture.playerDocumentWithResources(richer, List.of(
                                PlayerLeaderboardTestFixture.resourceElement("gem", 3, 2),
                                PlayerLeaderboardTestFixture.resourceElement("money", 1, 18))))));
        var names = Map.of(
                poorer, new LeaderboardEntry(poorer, 2L, List.of("Poor")),
                richer, new LeaderboardEntry(richer, 1L, List.of("Rich")));

        List<LeaderboardEntry> documentEntries = documentProvider.loadEntries(
                LeaderboardTestFixture.leaderboard(documentColumns, 10, Map.of(poorer, 2L, richer, 1L))).join();
        List<LeaderboardEntry> resourceEntries = resourceProvider.loadEntries(
                LeaderboardTestFixture.leaderboard(resourceColumns, 10, Map.of(poorer, 2L, richer, 1L))).join();

        assertEquals(List.of(richer, poorer), playerIdsOf(documentEntries),
                "the stored pairs are 9E17 then 1E18 and 1E18 is the larger number, so this provider's Java ranking "
                        + "has to reverse what it was handed: the database is never asked for an order it cannot "
                        + "express, and a mantissa-first order would put the poorer player on top while rendering "
                        + "both values correctly");
        assertEquals(List.of(richer, poorer), playerIdsOf(resourceEntries),
                "the same two pairs stored behind the same resource name must come out in the same order, which is "
                        + "the observable consequence of both providers sharing one BigNumber ranking rather than "
                        + "each carrying its own copy of the comparison");
        assertEquals(List.of(1L, 2L), ranksOf(documentEntries),
                "rank 1 is the quintillion on the document board, so the entry list's order and its ranks cannot "
                        + "have drifted apart");
        assertEquals(List.of(1L, 2L), ranksOf(resourceEntries),
                "and rank 1 is the same player on the resource board, which is the same fact about a board that was "
                        + "ranked by the other provider");

        Map<String, LeaderboardDataProvider> documentProviders = Map.of(
                PlayerLeaderboardDataProvider.KEY, documentProvider,
                PLAYER, new LeaderboardTestFixture.FixedProvider(PLAYER));
        Map<String, LeaderboardDataProvider> resourceProviders = Map.of(
                PlayerResourceLeaderboardDataProvider.KEY, resourceProvider,
                PLAYER, new LeaderboardTestFixture.FixedProvider(PLAYER));

        assertArrayEquals(new String[]{"Rich", "1000000000000000000", "1200"},
                assemble(documentColumns, documentProviders,
                        Map.of(PlayerLeaderboardDataProvider.KEY, keyed(documentEntries), PLAYER, names), richer),
                "the quintillion's own row carries the quintillion and its own plain value: an entry list in the right "
                        + "order but attached to the wrong ids would still render three cells of the right length, and "
                        + "would show every player somebody else's numbers");
        assertArrayEquals(new String[]{"Poor", "900000000000000000", "900"},
                assemble(documentColumns, documentProviders,
                        Map.of(PlayerLeaderboardDataProvider.KEY, keyed(documentEntries), PLAYER, names), poorer),
                "and the row below it carries the poorer player's own values, so the shared ranking did not collapse "
                        + "the two rows onto one");
        assertArrayEquals(new String[]{"Rich", "1000000000000000000", "300"},
                assemble(resourceColumns, resourceProviders,
                        Map.of(PlayerResourceLeaderboardDataProvider.KEY, keyed(resourceEntries), PLAYER, names), richer),
                "the resource board assembles the same way, through the other provider and a different kind of column "
                        + "declaration — so the order is the ranking's and not the column layout's");
        assertArrayEquals(new String[]{"Poor", "900000000000000000", "100"},
                assemble(resourceColumns, resourceProviders,
                        Map.of(PlayerResourceLeaderboardDataProvider.KEY, keyed(resourceEntries), PLAYER, names), poorer),
                "and the resource rows carry their own values too, read from their own positions in the array");
    }

    private static List<UUID> playerIdsOf(List<LeaderboardEntry> entries) {
        return entries.stream().map(LeaderboardEntry::playerId).toList();
    }

    private static List<Long> ranksOf(List<LeaderboardEntry> entries) {
        return entries.stream().map(LeaderboardEntry::rank).toList();
    }

    private static Map<UUID, LeaderboardEntry> keyed(List<LeaderboardEntry> entries) {
        Map<UUID, LeaderboardEntry> byPlayer = new HashMap<>();
        for (LeaderboardEntry entry : entries) {
            byPlayer.put(entry.playerId(), entry);
        }
        return byPlayer;
    }

    private static List<LeaderboardColumnDefinition> unevenColumns() {
        return List.of(
                LeaderboardTestFixture.statisticColumn("kills", true),
                LeaderboardTestFixture.displayNameColumn(),
                LeaderboardTestFixture.statisticColumn("wins", false));
    }

    private static String[] assemble(List<LeaderboardColumnDefinition> columns,
                                     Map<String, LeaderboardDataProvider> providers,
                                     Map<String, Map<UUID, LeaderboardEntry>> entriesByProvider,
                                     UUID playerId) {
        Map<LeaderboardColumnDefinition, Integer> cellIndexes =
                LeaderboardColumnAssembler.cellIndexes(columns, providers);
        return LeaderboardColumnAssembler.buildRow(columns, cellIndexes, entriesByProvider, playerId);
    }
}