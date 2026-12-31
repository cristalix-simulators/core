package dev.matswuuu.simulator.leaderboard;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.leaderboard.config.LeaderboardColumnDefinition;
import dev.matswuuu.simulator.leaderboard.config.LeaderboardConfig;
import dev.matswuuu.simulator.leaderboard.config.LeaderboardDefinition;
import dev.matswuuu.simulator.leaderboard.provider.LeaderboardDataProvider;
import dev.matswuuu.simulator.leaderboard.provider.LeaderboardEntry;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.common.world.AbstractWorldObject;
import gg.cristalix.wada.component.board.IBoardManager;
import gg.cristalix.wada.component.board.data.Board;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

/**
 * Writes the configured leaderboards to their Wada boards.
 *
 * <p>The service owns no data source of its own: every column names a {@link LeaderboardDataProvider}
 * in config, and this class resolves that provider per column, so adding a kind of column is a new
 * provider plus a config key, never a change here.
 */
@Slf4j
public class LeaderboardService {

    /**
     * Every configured leaderboard, in config order.
     *
     * <p>A {@link List} rather than a set, because nothing deduplicates these: {@link LeaderboardConfig}
     * deduplicates the definitions they are built from, and {@link Leaderboard}'s generated
     * {@code hashCode} covers {@code playerRanks} and {@code nextUpdate}, both mutated after insertion,
     * so a hashed collection could not answer a membership question about one of these correctly anyway.
     * Membership is never asked - {@link #getLeaderboard(String)} filters by board key - which is what
     * made the hash harmless to drop rather than a deduplication being lost.
     */
    private final List<Leaderboard> leaderboards = new ArrayList<>();
    private final Map<String, LeaderboardDataProvider> dataProviders = new HashMap<>();
    private final ConfigSupplier<LeaderboardConfig> leaderboardConfig;
    private volatile boolean leaderboardsBuilt;

    /**
     * The last refresh in the queue. Every refresh is chained onto it, so only one leaderboard
     * refresh runs at a time.
     *
     * <p>Refreshes are serialised because a ranking pass can be expensive. The {@code bigNumber} and
     * {@code player_resource} passes read every matching player document, and running several of them
     * at once stacks their results in memory. A production heap dump showed two such passes in flight
     * together holding 82% of the heap.
     *
     * <p>Guarded by {@code refreshLock}, together with {@link #queuedRefreshes}.
     */
    private static final Duration REFRESH_TIMEOUT = Duration.ofMinutes(2);

    private CompletableFuture<Void> refreshQueueTail = CompletableFuture.completedFuture(null);

    /**
     * Leaderboards that are queued or running. A leaderboard in here is not queued a second time, so
     * the queue cannot grow without bound when a refresh takes longer than the scheduler period.
     *
     * <p>Identity-based because {@link Leaderboard}'s generated {@code hashCode} covers fields that
     * change after it is built (see {@link #leaderboards}).
     */
    private final Set<Leaderboard> queuedRefreshes = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Object refreshLock = new Object();

    /**
     * Where each queued refresh starts. The previous refresh completes on the main thread (its board
     * write is posted there), so without this hop the next ranking pass would begin on the main thread.
     */
    private final Executor refreshExecutor;

    /**
     * Permission contexts are deliberately not a dependency here: the display name column is served
     * by {@link dev.matswuuu.simulator.leaderboard.provider.PlayerDisplayNameLeaderboardDataProvider},
     * which resolves them itself. Holding a second reference would let the two disagree about which
     * of them renders a name.
     */
    public LeaderboardService(ConfigSupplier<LeaderboardConfig> leaderboardConfig, Executor refreshExecutor) {
        this.leaderboardConfig = leaderboardConfig;
        this.refreshExecutor = refreshExecutor;
        leaderboardConfig.onReload(this::removeLeaderboards, this::addLeaderboards);
    }

    /**
     * Registers the source of the cells of one or more columns. Must happen before the first
     * {@link #updateLeaderboards(boolean)}, because every column's provider is resolved against this
     * registry when its leaderboard is built.
     */
    public void registerDataProvider(LeaderboardDataProvider provider) {
        String key = provider.getKey();
        // Checked before inserting, not after: putting first would replace the working provider and
        // then throw, leaving a rejected registration in charge of every column naming this key.
        if (dataProviders.containsKey(key)) {
            throw new IllegalStateException("Duplicate leaderboard data provider: %s".formatted(key));
        }

        dataProviders.put(key, provider);
    }

    /**
     * Builds the configured leaderboards on first use. Not done in the constructor, because
     * {@link #registerDataProvider} runs after construction and every column is validated against
     * that registry. {@code onReload} only fires on a reload, so without this nothing is built until one.
     */
    private synchronized void ensureLeaderboards() {
        if (leaderboardsBuilt) return;
        addLeaderboards(leaderboardConfig.get());
    }

    private synchronized void addLeaderboards(LeaderboardConfig leaderboardConfig) {
        List<Leaderboard> built = new ArrayList<>();
        for (LeaderboardDefinition leaderboardDefinition : leaderboardConfig.getLeaderboards()) {
            built.add(buildLeaderboard(leaderboardDefinition));
        }
        leaderboards.clear();
        leaderboards.addAll(built);
        leaderboardsBuilt = true;
    }

    /** As {@link #addLeaderboards(LeaderboardConfig)}: the same monitor, reached from a reload. */
    private synchronized void removeLeaderboards(LeaderboardConfig leaderboardConfig) {
        leaderboards.clear();
        leaderboardsBuilt = false;
    }

    private Leaderboard buildLeaderboard(LeaderboardDefinition leaderboardDefinition) {
        Set<Board> boards = leaderboardDefinition.getBoardKeys().stream()
                .map(boardKey -> {
                    Board board = (Board) Wada.get().getWorldObjectManager().findObjectByKey(boardKey);
                    if (board == null) {
                        throw new IllegalStateException("Board not found for key %s".formatted(boardKey));
                    }
                    validateColumns(leaderboardDefinition, board);
                    return board;
                })
                .collect(Collectors.toSet());

        return Leaderboard.builder()
                .columns(leaderboardDefinition.getColumns())
                .hiddenPlayers(leaderboardDefinition.getHiddenPlayers())
                .updateInterval(leaderboardDefinition.getUpdateInterval())
                .entriesLimit(leaderboardDefinition.getEntriesLimit())
                .showSelfContent(leaderboardDefinition.isShowSelfContent())
                .boards(boards)
                .build();
    }

    /**
     * Rejects a column layout that could never be rendered correctly, before the first board write.
     *
     * <p>Every check here turns a failure that would otherwise be silent - or that would surface as a
     * blank board minutes later - into a named configuration error at load time.
     */
    private void validateColumns(LeaderboardDefinition leaderboardDefinition, Board board) {
        String boardKey = board.getKey();
        List<LeaderboardColumnDefinition> columns = leaderboardDefinition.getColumns();
        // A `columns:` key written with nothing under it deserialises to null, overriding the field's
        // empty-list default, so the absence of columns reaches here as a null rather than an empty list.
        if (columns == null || columns.isEmpty()) {
            throw new IllegalStateException("Leaderboard must declare at least one column. boardKey=%s"
                    .formatted(boardKey));
        }
        for (LeaderboardColumnDefinition column : columns) {
            String providerKey = column.getProvider();
            if (!dataProviders.containsKey(providerKey)) {
                throw new IllegalStateException("Leaderboard column names an unregistered data provider. boardKey=%s, providerKey=%s"
                        .formatted(boardKey, providerKey));
            }
        }
        List<LeaderboardColumnDefinition> rankColumns = columns.stream()
                .filter(LeaderboardColumnDefinition::isRank)
                .toList();
        if (rankColumns.size() != 1) {
            throw new IllegalStateException("Leaderboard must declare exactly one ranking column. boardKey=%s, rankColumnCount=%s"
                    .formatted(boardKey, rankColumns.size()));
        }
        // Wada serialises board rows flat and row-major with no per-row column count, so a row whose
        // cell count disagrees with the board's column count is never rejected server-side: it just
        // shifts every later cell on the client, permanently. Checking the declared columns against
        // the board is what makes that unconfigurable - the service no longer writes the hardcoded
        // two-cell row that used to shift every board configured with a different width.
        if (columns.size() != board.getColumns().size()) {
            throw new IllegalStateException("Leaderboard column count does not match its board. boardKey=%s, columnCount=%s, boardColumnCount=%s"
                    .formatted(boardKey, columns.size(), board.getColumns().size()));
        }
        // Every column is offered to the provider that serves it, which is what knows what that column
        // needs beyond a provider key: a statistics column has to declare a criterion and a period that
        // agrees with the ranking column's, and a display name column needs neither. Asking the provider
        // rather than branching on its key is what keeps "adding a kind of column is a new provider plus a
        // config key" true - a second statistics-shaped provider used to get no validation at all.
        LeaderboardColumnDefinition rankColumn = rankColumns.get(0);
        for (LeaderboardColumnDefinition column : columns) {
            validateColumn(boardKey, dataProviders.get(column.getProvider()), column, rankColumn);
        }
    }

    /**
     * Asks the column's own provider whether it is configured the way that provider needs, naming the
     * board when it is not.
     *
     * <p>The board key is appended here rather than passed in, because
     * {@link LeaderboardColumnDefinition} does not carry it - and a configuration error that names no
     * board cannot be traced back to the file that caused it.
     */
    private void validateColumn(String boardKey, LeaderboardDataProvider provider,
                                LeaderboardColumnDefinition column, LeaderboardColumnDefinition rankColumn) {
        try {
            provider.validate(column, rankColumn);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("%s boardKey=%s".formatted(e.getMessage(), boardKey));
        }
    }

    /** The providers serving at least one column of this board, in column declaration order. */
    private List<LeaderboardDataProvider> servingProviders(Leaderboard leaderboard) {
        return LeaderboardColumnAssembler.servingProviders(leaderboard.getColumns(), dataProviders);
    }

    /**
     * The ranking provider's rows, keyed by player id, keeping the best row per player.
     *
     * <p>A duplicate player is kept leniently rather than rejected, and resolved by the same rule
     * {@link #updateLeaderboard(Leaderboard)} uses for the rank map, so the two can never disagree
     * about which of two rows for one player is the real one.
     *
     * <p>Package-private rather than private so a test can reach this rule by an ordinary call.
     * Reflection is not an option here at all: {@code getDeclaredMethod} resolves <em>every</em>
     * declared method of this class, including {@link #updateSelfLeaderboards(Player)}, and aborts with
     * {@code NoClassDefFoundError} because {@code org.bukkit} is {@code compileOnlyApi}.
     */
    Map<UUID, LeaderboardEntry> rankEntries(List<LeaderboardEntry> entries) {
        Map<UUID, LeaderboardEntry> entriesByPlayer = new HashMap<>(entries.size());
        for (LeaderboardEntry entry : entries) {
            entriesByPlayer.merge(entry.playerId(), entry,
                    (best, candidate) -> candidate.rank() < best.rank() ? candidate : best);
        }
        return entriesByPlayer;
    }

    /**
     * Runs one provider's targeted load, containing its failure to itself.
     *
     * <p>Without that containment a single failing provider completes the whole update cycle
     * exceptionally and leaves every other provider's cells unwritten, blanking the entire board for
     * one bad column - the same isolation {@code HudService#collect} applies per HUD provider. The
     * synchronous call is caught as well, because a provider that throws before handing back its
     * future would otherwise abort the cycle before any future exists to contain.
     *
     * <p>A provider that answers no future at all is contained the same way {@code HudService#collect}
     * contains one that answers {@code null}: the {@code NullPointerException} would otherwise escape
     * this method, abort {@link #loadRemainingColumns(Leaderboard, LeaderboardDataProvider, List)} and
     * fail the whole board cycle - defeating the isolation this method exists to provide, and taking
     * every other provider's cells down over one that had nothing to say.
     *
     * <p>Package-private rather than private for the reason given on {@link #rankEntries(List)}: it lets
     * a test drive all three failure shapes through an ordinary call, which is the only way to reach
     * this method at all.
     */
    CompletableFuture<Map<UUID, LeaderboardEntry>> loadEntries(Leaderboard leaderboard,
                                                                LeaderboardDataProvider provider,
                                                                Collection<UUID> playerIds) {
        try {
            CompletableFuture<Map<UUID, LeaderboardEntry>> loaded = provider.loadEntries(leaderboard, playerIds);
            if (loaded == null) {
                return CompletableFuture.completedFuture(Map.of());
            }
            return loaded.exceptionally(e -> noCells(leaderboard, provider, e));
        } catch (RuntimeException e) {
            return CompletableFuture.completedFuture(noCells(leaderboard, provider, e));
        }
    }

    private String boardKeys(Leaderboard leaderboard) {
        return leaderboard.getBoards().stream()
                .map(AbstractWorldObject::getKey)
                .collect(Collectors.joining(","));
    }

    /**
     * Reports one provider's failure and answers no cells for it.
     *
     * <p>Both failure modes - thrown before the future exists and completed into it - end here, so a
     * provider that fails either way costs this board its own columns for one pass and nothing else.
     */
    private Map<UUID, LeaderboardEntry> noCells(Leaderboard leaderboard, LeaderboardDataProvider provider,
                                                Throwable failure) {
        log.error("Leaderboard data provider failed. boardKeys={}, providerKey={}",
                boardKeys(leaderboard), provider.getKey(), failure);
        return Map.of();
    }

    /**
     * Loads the cells of every other provider serving this board, keyed by provider key.
     *
     * <p>The ranking provider is left out because it has already reported the same players in
     * {@link #updateLeaderboard(Leaderboard)}; asking it again for the same ids would only fetch the
     * same values twice.
     */
    private CompletableFuture<Map<String, Map<UUID, LeaderboardEntry>>> loadRemainingColumns(Leaderboard leaderboard,
                                                                                             LeaderboardDataProvider rankProvider,
                                                                                             List<UUID> playerIds) {
        Map<String, CompletableFuture<Map<UUID, LeaderboardEntry>>> loads = new HashMap<>();
        for (LeaderboardDataProvider provider : servingProviders(leaderboard)) {
            if (provider.getKey().equals(rankProvider.getKey())) continue;
            loads.put(provider.getKey(), loadEntries(leaderboard, provider, playerIds));
        }
        return CompletableFuture.allOf(loads.values().toArray(CompletableFuture[]::new))
                .thenApply(ignored -> {
                    Map<String, Map<UUID, LeaderboardEntry>> entriesByProvider = new HashMap<>(loads.size());
                    loads.forEach((providerKey, load) -> entriesByProvider.put(providerKey, load.join()));
                    return entriesByProvider;
                });
    }

    private void updateSelfLeaderboard(Player player, Leaderboard leaderboard) {
        // showSelfContent was configurable but read nowhere, so a board that asked for no self
        // content still sent one on every join and every refresh. Honoured now.
        if (!leaderboard.isShowSelfContent()) return;

        UUID playerId = player.getUniqueId();
        long rank = leaderboard.getPlayerRank(playerId);
        Map<String, CompletableFuture<Map<UUID, LeaderboardEntry>>> loads = new HashMap<>();
        for (LeaderboardDataProvider provider : servingProviders(leaderboard)) {
            loads.put(provider.getKey(), loadEntries(leaderboard, provider, List.of(playerId)));
        }
        Map<LeaderboardColumnDefinition, Integer> cellIndexes =
                LeaderboardColumnAssembler.cellIndexes(leaderboard.getColumns(), dataProviders);

        CompletableFuture.allOf(loads.values().toArray(CompletableFuture[]::new))
                .thenApply(ignored -> {
                    Map<String, Map<UUID, LeaderboardEntry>> entriesByProvider = new HashMap<>(loads.size());
                    loads.forEach((providerKey, load) -> entriesByProvider.put(providerKey, load.join()));
                    return LeaderboardColumnAssembler.buildRow(leaderboard.getColumns(), cellIndexes,
                            entriesByProvider, playerId);
                })
                .thenAccept(row -> {
                    IBoardManager boardManager = Wada.get().getBoardManager();
                    for (Board board : leaderboard.getBoards()) {
                        boardManager.sendSelfContent(board, player, (int) rank, row);
                    }
                })
                .exceptionally(e -> {
                    log.error("Failed to update self leaderboard. boardKeys={}, playerId={}",
                            boardKeys(leaderboard), playerId, e);
                    return null;
                });
    }

    /**
     * Queues one refresh behind every refresh already queued, unless this leaderboard is already
     * waiting or running.
     *
     * <p>The next refresh starts only when this one has completed, including its board write on the
     * main thread, whether it succeeded or failed. A failure, whether thrown synchronously or completed
     * into the future, is logged and never stops the queue.
     *
     * @return whether the refresh was queued
     */
    private boolean enqueueRefresh(Leaderboard leaderboard) {
        synchronized (refreshLock) {
            if (!queuedRefreshes.add(leaderboard)) {
                return false;
            }
            refreshQueueTail = refreshQueueTail
                    .thenComposeAsync(ignored -> runRefresh(leaderboard), refreshExecutor)
                    .whenComplete((ignored, e) -> {
                        synchronized (refreshLock) {
                            queuedRefreshes.remove(leaderboard);
                        }
                    });
            return true;
        }
    }

    /**
     * One refresh as a future that always completes normally, so the queue moves on after it.
     *
     * <p>Bounded by {@link #REFRESH_TIMEOUT}: with refreshes serialised, one that never completes (a
     * hung query, say) would otherwise stall every leaderboard behind it for good.
     */
    private CompletableFuture<Void> runRefresh(Leaderboard leaderboard) {
        try {
            return updateLeaderboard(leaderboard)
                    .orTimeout(REFRESH_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS)
                    .handle((ignored, e) -> {
                        if (e instanceof TimeoutException
                                || (e instanceof CompletionException && e.getCause() instanceof TimeoutException)) {
                            log.error("Leaderboard refresh timed out, moving on. boardKeys={}, timeout={}",
                                    boardKeys(leaderboard), REFRESH_TIMEOUT);
                        }
                        return null;
                    });
        } catch (RuntimeException e) {
            log.error("Failed to update leaderboard. boardKeys={}", boardKeys(leaderboard), e);
            return CompletableFuture.completedFuture(null);
        }
    }

    /**
     * Refreshes one leaderboard. The returned future completes after the boards have been written, or
     * after the failure has been logged.
     */
    private CompletableFuture<?> updateLeaderboard(Leaderboard leaderboard) {
        LeaderboardColumnDefinition rankColumn = leaderboard.getColumns().stream()
                .filter(LeaderboardColumnDefinition::isRank)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Leaderboard must declare exactly one ranking column. boardKeys=%s"
                        .formatted(boardKeys(leaderboard))));
        LeaderboardDataProvider rankProvider = dataProviders.get(rankColumn.getProvider());

        return rankProvider.loadEntries(leaderboard)
                .thenApply(entries -> entries.stream()
                        .filter(entry -> !leaderboard.getHiddenPlayers().contains(entry.playerId()))
                        .toList()
                )
                .thenCompose(entries -> {
                    // A duplicate player id cannot arise from the built-in statistics provider - one
                    // Mongo document per player - but the provider interface is public, and the default
                    // two-argument Collectors.toMap throws IllegalStateException on a duplicate key. It
                    // throws inside this stage, so the board is never written again while its self content
                    // keeps serving stale ranks, and the message names neither the board nor the provider.
                    // Keeping the better rank instead makes one malformed row cost that row its place rather
                    // than the whole board its refresh, and it matches "best rank wins".
                    leaderboard.setPlayerRanks(entries.stream()
                            .collect(Collectors.toMap(LeaderboardEntry::playerId, LeaderboardEntry::rank, Math::min)));

                    // Ranks are set before anything is rendered: self content reports the player's own
                    // place, so it has to observe this refresh's ranks and not the previous ones.
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        updateSelfLeaderboard(player, leaderboard);
                    }

                    List<UUID> playerIds = entries.stream().map(LeaderboardEntry::playerId).toList();
                    return loadRemainingColumns(leaderboard, rankProvider, playerIds)
                            .thenApply(remaining -> {
                                Map<String, Map<UUID, LeaderboardEntry>> entriesByProvider = new HashMap<>(remaining);
                                entriesByProvider.put(rankProvider.getKey(), rankEntries(entries));

                                Map<LeaderboardColumnDefinition, Integer> cellIndexes =
                                        LeaderboardColumnAssembler.cellIndexes(leaderboard.getColumns(), dataProviders);
                                return entries.stream()
                                        .map(entry -> LeaderboardColumnAssembler.buildRow(leaderboard.getColumns(),
                                                cellIndexes, entriesByProvider, entry.playerId()))
                                        .toList();
                            });
                })
                .whenCompleteAsync((content, e) -> {
                    if (e != null) {
                        log.error("Failed to update leaderboard. boardKeys={}", boardKeys(leaderboard), e);
                        return;
                    }

                    for (Board board : leaderboard.getBoards()) {
                        board.clearContent();
                        content.forEach(board::addContent);
                        Wada.get().getBoardManager().updateContent(board);
                    }

                    log.info("Updated leaderboard. boardKeys={}", boardKeys(leaderboard));
                }, MinecraftServer.SERVER::postToMainThread);
    }

    public Optional<Leaderboard> getLeaderboard(String id) {
        ensureLeaderboards();
        return leaderboards.stream()
                .filter(leaderboard -> leaderboard.getBoards().stream()
                        .anyMatch(board -> board.getKey().equals(id)))
                .findFirst();
    }

    public void updateLeaderboards(boolean force) {
        ensureLeaderboards();
        // A snapshot, not the live list: a /config reload clears it on the main thread while this loop
        // runs on the scheduler thread, and the ConcurrentModificationException that would raise at the
        // loop head escapes this method - before the per-leaderboard try - and kills the periodic task by
        // the same mechanism a bad config does.
        for (Leaderboard leaderboard : List.copyOf(leaderboards)) {
            // One leaderboard must not take the rest of the tick down with it. Failures inside a refresh
            // are contained by runRefresh. This catch is for anything that throws while it is queued.
            try {
                if (!force && !leaderboard.shouldUpdate()) continue;
                // Queued rather than started: refreshes run one at a time (see refreshQueueTail). A
                // leaderboard still waiting or running from an earlier tick is skipped, and its next
                // update is not pushed back, so it is picked up again on the first tick after it finishes.
                if (!enqueueRefresh(leaderboard)) continue;
                leaderboard.setNextUpdate(System.currentTimeMillis() + leaderboard.getUpdateInterval().toMillis());
            } catch (RuntimeException e) {
                log.error("Failed to update leaderboard. boardKeys={}", boardKeys(leaderboard), e);
            }
        }
    }

    public void updateSelfLeaderboards(Player player) {
        ensureLeaderboards();
        // Snapshot for the same reason as in updateLeaderboards: this runs on the main thread on a
        // player join while a reload can clear the list underneath it.
        for (Leaderboard leaderboard : List.copyOf(leaderboards)) {
            try {
                updateSelfLeaderboard(player, leaderboard);
            } catch (RuntimeException e) {
                log.error("Failed to update self leaderboard. boardKeys={}, playerId={}",
                        boardKeys(leaderboard), player.getUniqueId(), e);
            }
        }
    }

    public long getPlayerRank(UUID playerId, String leaderboardId) {
        Leaderboard leaderboard = getLeaderboard(leaderboardId)
                .orElseThrow(() -> new IllegalStateException("No leaderboard found with id: %s".formatted(leaderboardId)));
        return leaderboard.getPlayerRank(playerId);
    }

}
