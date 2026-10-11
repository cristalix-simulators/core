package dev.matswuuu.simulator.leaderboard;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.leaderboard.config.LeaderboardColumnDefinition;
import dev.matswuuu.simulator.leaderboard.config.LeaderboardConfig;
import dev.matswuuu.simulator.leaderboard.provider.LeaderboardDataProvider;
import dev.matswuuu.simulator.leaderboard.provider.LeaderboardEntry;
import dev.matswuuu.simulator.leaderboard.provider.PlayerDisplayNameLeaderboardDataProvider;
import dev.matswuuu.simulator.leaderboard.provider.PlayerStatisticsLeaderboardDataProvider;
import gg.cristalix.wada.component.board.data.Board;
import ru.cristalix.core.database.document.IDocument;
import ru.cristalix.core.database.nosql.mongo.MongoDocument;
import ru.cristalix.core.network.packages.GroupData;
import ru.cristalix.core.permissions.BaseGroup;
import ru.cristalix.core.permissions.CustomProfile;
import ru.cristalix.core.permissions.GroupType;
import ru.cristalix.core.permissions.IGroup;
import ru.cristalix.core.permissions.IPermissionContext;
import ru.cristalix.core.permissions.IPermissionService;
import ru.cristalix.core.permissions.PermissionContext;
import ru.cristalix.core.statistic.IPlayerStatisticService;
import ru.cristalix.core.statistic.StatisticPeriod;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Scaffolding for the leaderboard suites.
 *
 * <p>Everything here exists to work around one documented constraint: the only artifact carrying
 * {@code org.bukkit} is the 62 MB server jar, which is {@code compileOnlyApi} and therefore on the
 * test <em>compile</em> classpath but not the test <em>runtime</em> one. Two consequences shape
 * every stub below.
 *
 * <p><b>The Wada board.</b> Both providers read {@code leaderboard.getBoard().getKey()} — for a debug
 * log and for an error message respectively — and {@link Board}'s only constructor takes an
 * {@code org.bukkit.Location}, so no test can build one the ordinary way. {@link #board(String)}
 * therefore allocates the instance without running a constructor. Only {@code getKey()} is ever
 * called on it, and that is reached through {@code AbstractWorldObject#setKey(String)}, whose
 * signature names no Bukkit type; the board's columns and content stay null, which is harmless
 * because nothing under test reads them. Nothing in this file names {@code org.bukkit} at all, so
 * unlike {@code QuestTestFixture} and {@code DonateTestFixture} it needs no
 * {@code exclude(...)} entry in {@code plugin/build.gradle.kts}.
 *
 * <p><b>Core API.</b> {@code ru.cristalix.core:bukkit-api} is appended to the test runtime classpath
 * by the {@code cristalixCoreTest} configuration, so {@link IDocument}, {@link IPlayerStatisticService}
 * and {@link IPermissionService} are all usable — as real implementations rather than as interfaces
 * to be faked. The documents are therefore real {@link MongoDocument}s over a real map, and the
 * display names are produced by a real {@link PermissionContext},
 * whose {@code toDisplayName()} prefixes the username rather than echoing it.
 */
final class LeaderboardTestFixture {

    /**
     * One fixed period for every statistic column. It is a constant rather than a parameter because
     * one fetch reads the whole period map: a column on a different period would read a value that
     * was never fetched, and no test here wants that case.
     */
    static final StatisticPeriod PERIOD = StatisticPeriod.WEEK;

    private LeaderboardTestFixture() {
    }

    /**
     * {@code ConfigSupplier} is not a functional interface — it declares {@code get()} and
     * {@code onReload(Consumer, Consumer)} — so a fixture cannot hand one back as a lambda and has
     * to implement both. A real but empty {@link LeaderboardConfig} is supplied rather than a
     * {@code null}: {@code LeaderboardService}'s constructor only registers the reload callbacks, and
     * the suites that use this never build a board from the config, so nothing here reloads.
     */
    static ConfigSupplier<LeaderboardConfig> emptyLeaderboardConfig() {
        LeaderboardConfig value = new LeaderboardConfig();
        return new ConfigSupplier<>() {
            @Override
            public LeaderboardConfig get() {
                return value;
            }

            @Override
            public void onReload(Consumer<LeaderboardConfig> before, Consumer<LeaderboardConfig> after) {
            }
        };
    }

    /**
     * A board with a real key and nothing else. See the class comment for why it is allocated rather
     * than constructed.
     */
    private static Board board(String key) {
        try {
            Class<?> unsafeType = Class.forName("sun.misc.Unsafe");
            var theUnsafe = unsafeType.getDeclaredField("theUnsafe");
            theUnsafe.setAccessible(true);
            Object unsafe = theUnsafe.get(null);
            Board board = (Board) unsafeType.getMethod("allocateInstance", Class.class)
                    .invoke(unsafe, Board.class);
            board.setKey(key);
            return board;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not allocate a test board", e);
        }
    }

    /**
     * A leaderboard over {@code columns}, with every player ranked at {@code -1} unless the caller
     * says otherwise. The board is the only thing the providers read besides the columns, and they
     * read nothing off it but its key.
     */
    static Leaderboard leaderboard(List<LeaderboardColumnDefinition> columns) {
        return leaderboard(columns, 10);
    }

    /** As {@link #leaderboard(List)}, with the entries limit the ranking fetch is asked for. */
    static Leaderboard leaderboard(List<LeaderboardColumnDefinition> columns, int entriesLimit) {
        return leaderboard(columns, entriesLimit, Map.of());
    }

    /** As {@link #leaderboard(List)}, with the ranks a previous ranking pass would have written. */
    static Leaderboard leaderboard(List<LeaderboardColumnDefinition> columns,
                                   int entriesLimit,
                                   Map<UUID, Long> playerRanks) {
        return Leaderboard.builder()
                .columns(columns)
                .hiddenPlayers(Set.of())
                .entriesLimit(entriesLimit)
                .playerRanks(playerRanks)
                .board(board("leaderboard-test"))
                .build();
    }

    /** A column served by {@link PlayerStatisticsLeaderboardDataProvider}, reading {@code criterion}. */
    static LeaderboardColumnDefinition statisticColumn(String criterion, boolean rank) {
        LeaderboardColumnDefinition column = new LeaderboardColumnDefinition();
        column.setProvider(PlayerStatisticsLeaderboardDataProvider.KEY);
        column.setCriterion(criterion);
        column.setPeriod(PERIOD);
        column.setRank(rank);
        return column;
    }

    /** A column served by {@link PlayerDisplayNameLeaderboardDataProvider}. */
    static LeaderboardColumnDefinition displayNameColumn() {
        LeaderboardColumnDefinition column = new LeaderboardColumnDefinition();
        column.setProvider(PlayerDisplayNameLeaderboardDataProvider.KEY);
        return column;
    }

    /**
     * A real statistic document over {@code keysAndValues}, read back with the same
     * {@code get}/{@code getUUID} accessors production reads it with.
     *
     * <p>{@code MongoDocument} stores what it is given and {@code getUUID} parses a string, so the
     * player id has to be written as a {@link UUID}'s {@code toString()} — which is also how the
     * statistic service appends it.
     */
    static IDocument document(Object... keysAndValues) {
        MongoDocument document = new MongoDocument();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            document.put((String) keysAndValues[i], keysAndValues[i + 1]);
        }
        return document;
    }

    /** A document for {@code playerId}, with the {@code _id} marker the statistic service appends. */
    static IDocument statisticDocument(UUID playerId, Object... criteriaAndValues) {
        MongoDocument document = new MongoDocument();
        document.put("_id", playerId.toString());
        for (int i = 0; i < criteriaAndValues.length; i += 2) {
            document.put((String) criteriaAndValues[i], criteriaAndValues[i + 1]);
        }
        return document;
    }

    /**
     * The display name a real {@link PermissionContext} renders for
     * {@code username}.
     *
     * <p>Asked of a freshly built context rather than written out as a literal, because the point of
     * using the real class is that the provider renders whatever {@code toDisplayName()} returns —
     * including the group prefix, which a test that asserted on the bare username would not notice
     * being dropped.
     */
    static String displayNameOf(String username) {
        return permissionContext(UUID.randomUUID(), username).toDisplayName();
    }

    private static IPermissionContext permissionContext(UUID id, String username) {
        IGroup group = BaseGroup.builder().name("default").fullName("Default").build();
        // Mutable collections: the constructor's registerGroup adds the group's permissions into
        // whatever set it was handed, so an immutable Set.of() fails with UnsupportedOperationException.
        return new PermissionContext(id, username, CustomProfile.EMPTY,
                group, group, null, new HashMap<>(), new HashSet<>(), null);
    }

    /**
     * Answers whatever ranking response the suite hands it and counts what was asked for.
     *
     * <p>The two {@code requestRating} overloads that take a {@link UUID} throw rather than answering,
     * mirroring {@code MongoPlayerStatisticService}, whose implementations of them all throw
     * {@code RuntimeException("Not possible in this implementation, use RedisPlayerStatisticService")}.
     * A fake that quietly answered there would let a provider regress onto the unusable overload
     * without a single test noticing; here the regression fails loudly instead.
     */
    static final class StubStatisticService implements IPlayerStatisticService {

        private final Map<Long, IDocument> ratingRows;
        private final Map<UUID, IDocument> cachedDocuments;
        private int ratingCalls;
        private int uuidRatingCalls;
        private int cachedStatisticCalls;
        private String lastCriterion;
        private int lastLimit;
        private StatisticPeriod lastPeriod;

        StubStatisticService(Map<Long, IDocument> ratingRows, Map<UUID, IDocument> cachedDocuments) {
            this.ratingRows = ratingRows;
            this.cachedDocuments = cachedDocuments;
        }

        /**
         * The response is taken exactly as handed over, iteration order included, because the
         * iteration order of a real Mongo response map is unspecified — which is the whole reason the
         * provider sorts by the rank key itself.
         *
         * <p>Held as handed over, not rebuilt: {@link Map#of} randomises iteration order per JVM
         * run, so a suite asserting a row order would pass or fail depending on the run. A suite
         * about ordering has to hand over an order it chose, which is what a {@code LinkedHashMap}
         * in the test says.
         */
        static StubStatisticService answeringRating(Map<Long, IDocument> ratingRows) {
            return new StubStatisticService(ratingRows, Map.of());
        }

        static StubStatisticService answeringCached(Map<UUID, IDocument> cachedDocuments) {
            return new StubStatisticService(Map.of(), cachedDocuments);
        }

        /** How many {@code requestRating} calls of any overload were made. */
        int ratingCalls() {
            return ratingCalls;
        }

        /** How many of those took a player id, i.e. reached an overload the real service refuses. */
        int uuidRatingCalls() {
            return uuidRatingCalls;
        }

        int cachedStatisticCalls() {
            return cachedStatisticCalls;
        }

        String lastCriterion() {
            return lastCriterion;
        }

        int lastLimit() {
            return lastLimit;
        }

        StatisticPeriod lastPeriod() {
            return lastPeriod;
        }

        @Override
        public CompletableFuture<Map<Long, IDocument>> requestRating(String criterion, int limit,
                                                                      StatisticPeriod period) {
            ratingCalls++;
            lastCriterion = criterion;
            lastLimit = limit;
            lastPeriod = period;
            return CompletableFuture.completedFuture(ratingRows);
        }

        @Override
        public CompletableFuture<Map<Long, IDocument>> requestRating(UUID playerId, String criterion,
                                                                      StatisticPeriod period) {
            ratingCalls++;
            uuidRatingCalls++;
            throw new UnsupportedOperationException(
                    "Not possible in this implementation, use RedisPlayerStatisticService");
        }

        @Override
        public CompletableFuture<Map<Long, IDocument>> requestRating(UUID playerId, String criterion,
                                                                      String period, StatisticPeriod statisticPeriod) {
            ratingCalls++;
            uuidRatingCalls++;
            throw new UnsupportedOperationException(
                    "Not possible in this implementation, use RedisPlayerStatisticService");
        }

        @Override
        public CompletableFuture<Map<Long, IDocument>> requestRating(String criterion, String serverId,
                                                                      int limit, StatisticPeriod period) {
            ratingCalls++;
            return CompletableFuture.completedFuture(ratingRows);
        }

        @Override
        public CompletableFuture<Map<Long, IDocument>> requestRating(String criterion, int limit, int offset,
                                                                      StatisticPeriod period) {
            ratingCalls++;
            return CompletableFuture.completedFuture(ratingRows);
        }

        @Override
        public CompletableFuture<Map<Long, IDocument>> requestRating(String criterion, String serverId, int limit,
                                                                      int offset, StatisticPeriod period) {
            ratingCalls++;
            return CompletableFuture.completedFuture(ratingRows);
        }

        @Override
        public IDocument requestCachedStatistic(UUID playerId, StatisticPeriod period) {
            cachedStatisticCalls++;
            lastPeriod = period;
            return cachedDocuments.get(playerId);
        }

        @Override
        public IDocument requestCachedStatistic(UUID playerId, String serverId, StatisticPeriod period) {
            return cachedDocuments.get(playerId);
        }

        @Override
        public CompletableFuture<IDocument> requestStatistic(UUID playerId, StatisticPeriod period) {
            return CompletableFuture.completedFuture(cachedDocuments.get(playerId));
        }

        @Override
        public CompletableFuture<IDocument> requestStatistic(UUID playerId, String serverId,
                                                              StatisticPeriod period) {
            return CompletableFuture.completedFuture(cachedDocuments.get(playerId));
        }

        @Override
        public CompletableFuture<IDocument> addStatistic(UUID playerId, Object value) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<IDocument> addStatistic(UUID playerId, String criterion, Object value) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<IDocument> addStatistic(UUID playerId, String criterion, Number value) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<IDocument> addStatistic(UUID playerId, String criterion, String serverId,
                                                          Number value) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<IDocument> clearStatistic(UUID playerId, String criterion) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<IDocument> clearStatistic(UUID playerId, String criterion, String serverId) {
            return CompletableFuture.completedFuture(null);
        }

        /**
         * {@code IPlayerStatisticService} extends {@code IService}, whose only two members
         * ({@code enable} and {@code disable}) are default, so the sixteen declared methods above are
         * all there is to answer. Two of them are what the provider under test actually calls; the two
         * that take a player id throw, as described above; and the remaining twelve complete empty
         * rather than throwing, for the same reason {@code DonateTestFixture} does it that way — a
         * stub that threw would report a failure the production code never had the chance to cause.
         */
    }

    /**
     * Answers a context per player and counts which of the two overloads was used.
     *
     * <p>{@link #getPermissionContextList(List)} answers in <em>reverse</em> input order, which is a
     * perfectly legal answer for an overload that documents no ordering. It is built that way on
     * purpose: a provider that zipped the batch answer positionally onto the requested ids would put
     * every name on the wrong player, and this is the only stub shape that makes that mistake show
     * up as wrong output rather than as right output.
     */
    static final class StubPermissionService implements IPermissionService {

        private final Function<UUID, CompletableFuture<IPermissionContext>> resolver;
        private int perPlayerCalls;
        private int batchCalls;

        StubPermissionService(Function<UUID, CompletableFuture<IPermissionContext>> resolver) {
            this.resolver = resolver;
        }

        /** Every id in {@code usernames} resolves to a real context rendering that username. */
        static StubPermissionService servingNames(Map<UUID, String> usernames) {
            return new StubPermissionService(playerId -> {
                String username = usernames.get(playerId);
                return username == null ? null
                        : CompletableFuture.completedFuture(permissionContext(playerId, username));
            });
        }

        /**
         * The service hands back no future at all, which is what a service that has not loaded the
         * player can do. Distinct from {@link #answeringNullContexts()}: one fails before the future
         * exists, the other fails inside it, and a provider that guards only one of them NPEs on the
         * other.
         */
        static StubPermissionService answeringNoFuture() {
            return new StubPermissionService(playerId -> null);
        }

        /** The service answers a future that completes with nothing. */
        static StubPermissionService answeringNullContexts() {
            return new StubPermissionService(playerId -> CompletableFuture.completedFuture(null));
        }

        int perPlayerCalls() {
            return perPlayerCalls;
        }

        int batchCalls() {
            return batchCalls;
        }

        @Override
        public CompletableFuture<IPermissionContext> getPermissionContext(UUID playerId) {
            perPlayerCalls++;
            return resolver.apply(playerId);
        }

        @Override
        public CompletableFuture<List<IPermissionContext>> getPermissionContextList(List<UUID> playerIds) {
            batchCalls++;
            List<IPermissionContext> reversed = new ArrayList<>();
            for (int i = playerIds.size() - 1; i >= 0; i--) {
                CompletableFuture<IPermissionContext> future = resolver.apply(playerIds.get(i));
                if (future != null) {
                    reversed.add(future.join());
                }
            }
            return CompletableFuture.completedFuture(reversed);
        }

        // -----------------------------------------------------------------------------------
        // Everything below is never on a path under test and is inert for the same reason the
        // statistic stub's is. None of these signatures names a Bukkit type, so no member of this
        // class needs the server jar to be reflected over.
        // -----------------------------------------------------------------------------------

        @Override
        public boolean areGroupsLoaded() {
            return true;
        }

        @Override
        public Collection<IGroup> getRegisteredGroups() {
            return List.of();
        }

        @Override
        public Set<IGroup> getGroupsByBranch(String branch) {
            return Set.of();
        }

        @Override
        public void registerGroup(IGroup group) {
        }

        @Override
        public void removeGroup(String groupName) {
        }

        @Override
        public IGroup getGroup(String groupName) {
            return null;
        }

        @Override
        public CompletableFuture<IPermissionContext> loadPermissions(UUID playerId) {
            return getPermissionContext(playerId);
        }

        @Override
        public String toDisplayName(GroupData groupData, String fallback) {
            return fallback;
        }

        @Override
        public void unloadPermissions(UUID playerId) {
        }

        @Override
        public boolean arePermissionsLoaded(UUID playerId) {
            return resolver.apply(playerId) != null;
        }

        @Override
        public IPermissionContext getPermissionContextDirect(UUID playerId) {
            CompletableFuture<IPermissionContext> future = resolver.apply(playerId);
            return future == null ? null : future.join();
        }

        @Override
        public Set<String> getDefaultPermissions() {
            return Set.of();
        }

        @Override
        public void setDefaultPermissions(Iterable<String> permissions, boolean replace) {
        }

        @Override
        public CompletableFuture<IGroup> getStaffGroup(UUID playerId) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<IGroup> getDonateGroup(UUID playerId) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<IGroup> getPlayerGroup(UUID playerId, GroupType type) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<IGroup> getBestGroup(UUID playerId) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<IGroup> getDisplayGroup(UUID playerId) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<String> getPlayerPrefix(UUID playerId) {
            return CompletableFuture.completedFuture("");
        }

        @Override
        public CompletableFuture<String> getNameColor(UUID playerId) {
            return CompletableFuture.completedFuture("");
        }

        @Override
        public void invalidateContextCache(UUID playerId) {
        }

        @Override
        public boolean isStaffMember(UUID playerId) {
            return false;
        }

        @Override
        public boolean isDonator(UUID playerId) {
            return false;
        }

        @Override
        public boolean hasPermission(UUID playerId, String permission) {
            return false;
        }

        @Override
        public void setPlayerPermissions(Function<UUID, Iterable<String>> permissionsResolver) {
        }

        @Override
        public void applyPermissionsTable(Map<String, Set<String>> table) {
        }

        @Override
        public CompletableFuture<Map<String, Set<String>>> getPermissionsTable() {
            return CompletableFuture.completedFuture(Map.of());
        }

        @Override
        public void enableTablePermissions() {
        }

        @Override
        public void subscribeForPermissionsTable() {
        }

        @Override
        public void unsubscribeFromPermissionsTable() {
        }

        @Override
        public void subscribeForRolesMap() {
        }

        @Override
        public void unsubscribeFromRolesMap() {
        }

        @Override
        public Set<String> getGroupNames() {
            return Set.of();
        }
    }

    /**
     * A provider that answers nothing, existing only so the assembler tests can register one under a
     * chosen key and decide what its columns are.
     *
     * <p>The key is the whole of its behaviour: {@code getSupportedColumns} is the interface default,
     * which filters the board's columns by that key, so a test says which columns a provider serves
     * purely by choosing where in the column list its key appears.
     */
    static final class FixedProvider implements LeaderboardDataProvider {

        private final String key;

        FixedProvider(String key) {
            this.key = key;
        }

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
            return CompletableFuture.completedFuture(Map.of());
        }
    }

}