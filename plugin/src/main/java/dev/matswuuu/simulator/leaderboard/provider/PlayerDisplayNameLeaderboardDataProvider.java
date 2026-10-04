package dev.matswuuu.simulator.leaderboard.provider;

import dev.matswuuu.simulator.leaderboard.Leaderboard;
import ru.cristalix.core.permissions.IPermissionContext;
import ru.cristalix.core.permissions.IPermissionService;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Serves the built-in display name column: one cell per player, rendered from their permission
 * context.
 *
 * <p>This provider renders names, it does not rank anything, so it is only ever asked for the
 * targeted overload — the one given the players another column already established. It cannot
 * answer the ranking overload, because there is no statistic here to order players by and no player
 * set to begin from.
 */
public class PlayerDisplayNameLeaderboardDataProvider implements LeaderboardDataProvider {

    public static final String KEY = "player";

    private final IPermissionService permissionService;

    public PlayerDisplayNameLeaderboardDataProvider(IPermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @Override
    public String getKey() {
        return KEY;
    }

    /**
     * Always throws: there is nothing here that could discover who belongs on a board.
     *
     * <p>Failing loudly is the point. Silently returning no rows would leave the board blank and
     * read as "nobody has played yet", and returning rows in an arbitrary order would put a
     * non-ranking column in charge of the board's row order.
     */
    @Override
    public CompletableFuture<List<LeaderboardEntry>> loadEntries(Leaderboard leaderboard) {
        throw new IllegalStateException(
                "Provider '%s' cannot discover leaderboard players; it is only valid on non-ranking columns. boardKey=%s"
                        .formatted(KEY, leaderboard.getBoard().getKey()));
    }

    /**
     * Resolves each player's display name and keys the cells by player id, in the order the ids
     * were given.
     *
     * <p>Contexts are resolved one player at a time rather than through the batch
     * {@code getPermissionContextList}. That batch overload returns contexts with no documented
     * ordering guarantee relative to its input, so pairing them up positionally would silently
     * attribute names to the wrong players whenever the service answers out of order — and the
     * callers that consume these entries do exactly that kind of positional zip. Resolving per
     * player makes the mapping structural instead: the id is the key, so a context can only ever
     * reach the player it was asked for.
     *
     * <p>Ranks are copied from the leaderboard rather than discovered here; this provider has no
     * opinion on who is ahead of whom.
     *
     * <p>The cell count equals the number of columns this provider serves, which is the assembler's
     * index contract: {@code LeaderboardColumnAssembler} puts the k-th served column at index k, so an
     * entry with fewer cells than that renders every column past the missing one blank — with no
     * error anywhere, because Wada carries no per-row column count. A board may declare any number of
     * display name columns, and every one of them gets the name here.
     */
    @Override
    public CompletableFuture<Map<UUID, LeaderboardEntry>> loadEntries(Leaderboard leaderboard,
                                                                     Collection<UUID> playerIds) {
        int servedColumns = getSupportedColumns(leaderboard).size();
        Map<UUID, CompletableFuture<String>> pending = new LinkedHashMap<>();
        for (UUID playerId : playerIds) {
            pending.put(playerId, resolveDisplayName(playerId));
        }

        return CompletableFuture.allOf(pending.values().toArray(CompletableFuture[]::new))
                .thenApply(ignored -> {
                    Map<UUID, LeaderboardEntry> entries = new LinkedHashMap<>();
                    pending.forEach((playerId, displayName) -> entries.put(playerId,
                            new LeaderboardEntry(playerId, leaderboard.getPlayerRank(playerId),
                                    Collections.nCopies(servedColumns, displayName.join()))));
                    return entries;
                });
    }

    /**
     * Resolves one player's display name, degrading to an empty cell rather than failing.
     *
     * <p>A player the permission service has no context for — never seen, or not loaded yet — has
     * no name to show. An empty cell says that; a null would throw while the board is being
     * assembled and take every other row down with it.
     */
    private CompletableFuture<String> resolveDisplayName(UUID playerId) {
        CompletableFuture<IPermissionContext> future = permissionService.getPermissionContext(playerId);
        if (future == null) {
            return CompletableFuture.completedFuture("");
        }
        return future.thenApply(context -> context == null ? "" : context.toDisplayName());
    }

}
