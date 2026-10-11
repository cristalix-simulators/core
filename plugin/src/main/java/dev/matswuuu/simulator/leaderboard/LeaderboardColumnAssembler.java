package dev.matswuuu.simulator.leaderboard;

import dev.matswuuu.simulator.leaderboard.config.LeaderboardColumnDefinition;
import dev.matswuuu.simulator.leaderboard.provider.LeaderboardDataProvider;
import dev.matswuuu.simulator.leaderboard.provider.LeaderboardEntry;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Turns per-provider cells into one board row, given only the board's declared columns.
 *
 * <p>Extracted from {@code LeaderboardService} so that the rule which decides, for each declared
 * column, which provider serves it and at which index into that provider's {@code cells} can be
 * exercised directly. The service cannot be: reflecting over it resolves
 * {@code updateSelfLeaderboards(org.bukkit.entity.Player)} and aborts with
 * {@code NoClassDefFoundError}, because the only artifact carrying {@code org.bukkit} is the server
 * jar and {@code compileOnlyApi} keeps that off the test runtime classpath.
 *
 * <p>Deliberately expressed over a column list and a provider map rather than over a
 * {@link Leaderboard}: nothing here reads the Wada board, a {@code Player} or
 * {@code MinecraftServer}, so the whole of it is reachable without a running server. The service
 * delegates rather than reimplementing, so there is one copy of this rule and one place for it to be
 * wrong.
 */
final class LeaderboardColumnAssembler {

    private LeaderboardColumnAssembler() {
    }

    /**
     * The providers serving at least one of {@code columns}, each listed once.
     *
     * <p>Keyed off the columns rather than off the registry's values, so a provider is listed for the
     * columns it actually serves and a provider registered for no column of this board is not asked
     * to describe itself. The order is not load-bearing — two providers never serve the same column,
     * so every one of them writes to a disjoint set of cells and the row comes out the same however
     * they are visited.
     */
    static List<LeaderboardDataProvider> servingProviders(List<LeaderboardColumnDefinition> columns,
                                                          Map<String, LeaderboardDataProvider> providers) {
        return columns.stream()
                .map(LeaderboardColumnDefinition::getProvider)
                .distinct()
                .map(providers::get)
                .toList();
    }

    /**
     * Each column's index within its own provider's cells.
     *
     * <p>A provider's cells are index-aligned to the columns that provider supports, not to all of
     * them, so assembling a row means mapping each declared column back to the position its provider
     * will have put it at. Keys are compared by identity: two identically configured columns are
     * equal by {@link LeaderboardColumnDefinition}'s generated equals, and they are two cells.
     */
    static Map<LeaderboardColumnDefinition, Integer> cellIndexes(List<LeaderboardColumnDefinition> columns,
                                                                Map<String, LeaderboardDataProvider> providers) {
        Map<LeaderboardColumnDefinition, Integer> indexes = new IdentityHashMap<>();
        for (LeaderboardDataProvider provider : servingProviders(columns, providers)) {
            List<LeaderboardColumnDefinition> supported = provider.getSupportedColumns(columns);
            for (int cellIndex = 0; cellIndex < supported.size(); cellIndex++) {
                indexes.put(supported.get(cellIndex), cellIndex);
            }
        }
        return indexes;
    }

    /**
     * Assembles one row by walking the declared columns in order, so a board's cells are exactly as
     * many as it has columns no matter how the providers split them.
     */
    static String[] buildRow(List<LeaderboardColumnDefinition> columns,
                             Map<LeaderboardColumnDefinition, Integer> cellIndexes,
                             Map<String, Map<UUID, LeaderboardEntry>> entriesByProvider,
                             UUID playerId) {
        List<String> row = new ArrayList<>(columns.size());
        for (LeaderboardColumnDefinition column : columns) {
            row.add(cell(entriesByProvider, cellIndexes, column, playerId));
        }
        return row.toArray(String[]::new);
    }

    /**
     * One column's cell for one player, or an empty cell.
     *
     * <p>A provider that has no entry for the player, a cell the provider left unfilled and a null
     * cell all render empty: the board serialises each cell as a string, so a null would reach the
     * client as a null rather than as a blank line.
     */
    private static String cell(Map<String, Map<UUID, LeaderboardEntry>> entriesByProvider,
                               Map<LeaderboardColumnDefinition, Integer> cellIndexes,
                               LeaderboardColumnDefinition column, UUID playerId) {
        Integer cellIndex = cellIndexes.get(column);
        if (cellIndex == null) return "";

        LeaderboardEntry entry = entriesByProvider.getOrDefault(column.getProvider(), Map.of()).get(playerId);
        if (entry == null) return "";

        List<String> cells = entry.cells();
        if (cellIndex >= cells.size()) return "";

        String cell = cells.get(cellIndex);
        return cell == null ? "" : cell;
    }

}