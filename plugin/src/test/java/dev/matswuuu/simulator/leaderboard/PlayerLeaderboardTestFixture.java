package dev.matswuuu.simulator.leaderboard;

import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.leaderboard.config.LeaderboardColumnDefinition;
import dev.matswuuu.simulator.leaderboard.provider.PlayerLeaderboardDataProvider;
import dev.matswuuu.simulator.leaderboard.provider.PlayerResourceLeaderboardDataProvider;
import org.bukkit.entity.Player;
import ru.cristalix.core.data.IPlayerDataService;
import ru.cristalix.core.data.event.PlayerDataLoadEvent;
import ru.cristalix.core.data.event.PlayerDataSaveEvent;
import ru.cristalix.core.database.FindOptions;
import ru.cristalix.core.database.document.IDocument;
import ru.cristalix.core.database.field.IDatabaseField;
import ru.cristalix.core.database.nosql.INoSQLDatabase;
import ru.cristalix.core.database.nosql.mongo.MongoDocument;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BinaryOperator;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Scaffolding for {@link PlayerLeaderboardDataProvider} and {@link PlayerResourceLeaderboardDataProvider}.
 *
 * <p>This file exists in its own right rather than inside {@link LeaderboardTestFixture} for exactly
 * one reason, and the reason is {@code org.bukkit}: {@link IPlayerDataService} declares
 * {@code requestData(org.bukkit.entity.Player)}, so any class implementing it here has a method
 * whose signature names a Bukkit type. The server jar is the only artifact carrying {@code org.bukkit}
 * and it is {@code compileOnlyApi} — on the test compile classpath, not the test runtime one — while
 * Gradle hands every class in the test output to JUnit and JUnit reflects over a candidate's entire
 * method list before deciding it holds no tests. That reflection resolves the {@code Player} return
 * type and aborts discovery for the <em>whole suite</em> with {@code NoClassDefFoundError}, taking
 * every unrelated test with it. Hence the {@code PlayerLeaderboardTestFixture} exclusion in
 * {@code plugin/build.gradle.kts}, for the same reason and with the same consequence as the
 * {@code QuestTestFixture} and {@code DonateTestFixture} exclusions: scaffolding is not a test class,
 * and nothing the leaderboard suites exercise calls a Bukkit-typed method.
 *
 * <p>Keeping it separate also keeps {@link LeaderboardTestFixture}'s documented property true — that
 * it names no Bukkit type and therefore needs no exclusion. Folding a Bukkit-typed stub in there
 * would have made that claim false and taken a fixture five other suites rely on down with it.
 *
 * <p><b>A {@code Proxy} cannot do this job.</b> It looks like it could: a dynamic proxy has no
 * hand-written signatures, so no Bukkit type would appear in this source. But building a proxy class
 * resolves every method's parameter and return types up front, so asking for a proxy of
 * {@link IPlayerDataService} itself throws {@code NoClassDefFoundError} for
 * {@code org.bukkit.entity.Player} on the spot, with no Bukkit on the classpath at all. The stubs are
 * therefore ordinary classes — and since the exclusion is needed either way, the database stub is
 * written the same way rather than half of this fixture being clever about a constraint the other half
 * cannot dodge.
 *
 * <p>The document builders below write the stored shape rather than a convenient one, including
 * {@link #playerDocumentWithResources(UUID, List)} taking the section's elements <em>in the order the
 * test wants them stored</em>: the whole question those documents exist to answer is what a provider
 * does with resources that are not at a fixed index.
 */
final class PlayerLeaderboardTestFixture {

    /**
     * A collection name that is not the real one, so an assertion against it cannot pass by accident.
     */
    static final String COLLECTION = "player_test_collection";

    private PlayerLeaderboardTestFixture() {
    }

    /** A column served by {@link PlayerLeaderboardDataProvider}, reading {@code path}. */
    static LeaderboardColumnDefinition playerDocumentColumn(String path, boolean rank) {
        LeaderboardColumnDefinition column = new LeaderboardColumnDefinition();
        column.setProvider(PlayerLeaderboardDataProvider.KEY);
        column.setPath(path);
        column.setRank(rank);
        return column;
    }

    /**
     * As {@link #playerDocumentColumn(String, boolean)}, declaring the value at {@code path} to be a
     * {@code {mantissa, exponent}} {@code BigNumber} rather than a plain number.
     */
    static LeaderboardColumnDefinition playerBigNumberColumn(String path, boolean rank) {
        LeaderboardColumnDefinition column = playerDocumentColumn(path, rank);
        column.setBigNumber(true);
        return column;
    }

    /** A column served by {@link PlayerResourceLeaderboardDataProvider}, reading {@code resource}. */
    static LeaderboardColumnDefinition resourceColumn(String resource, boolean rank) {
        LeaderboardColumnDefinition column = new LeaderboardColumnDefinition();
        column.setProvider(PlayerResourceLeaderboardDataProvider.KEY);
        column.setResource(resource);
        column.setRank(rank);
        return column;
    }

    /**
     * A player document for {@code playerId}, with the {@code id} field the provider reads.
     *
     * <p>The id is written as a {@link UUID}'s {@code toString()} because that is what the stored
     * shape is: {@code MongoModule} serialises {@code SimulatorPlayerDocument} with Jackson, which
     * renders a {@code UUID} as a JSON string, and the document is then reloaded with
     * {@code createDocument().fromJson(json)}.
     */
    static IDocument playerDocument(UUID playerId, Object... keysAndValues) {
        MongoDocument document = new MongoDocument();
        document.put("id", playerId.toString());
        for (int i = 0; i < keysAndValues.length; i += 2) {
            document.put((String) keysAndValues[i], keysAndValues[i + 1]);
        }
        return document;
    }

    /**
     * The stored shape of a {@code BigNumber}: {@code BigNumberDocument}'s {@code double mantissa} and
     * {@code long exponent}.
     *
     * <p>As a plain {@link Map} because that is what the server's own writer produces: {@code MongoModule}
     * hands Jackson a document object, and Core API reads the result back through {@code fromJson}, so
     * every nested object in the stored collection is a map. A fixture writing the pair as two separate
     * keys on the parent, or as a class, would be describing a document that is never written.
     */
    static Map<String, Object> bigNumber(double mantissa, long exponent) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("mantissa", mantissa);
        value.put("exponent", (double) exponent);
        return value;
    }

    /**
     * One element of the inventory section, as {@code GameObjectDocument.from} writes a
     * {@link GameResource}: the {@code type} Jackson's polymorphic discriminator adds, the name, and the
     * {@code BigNumber} value.
     *
     * <p>The {@code type} is written because it is in the stored document, and because a suite about
     * picking the right element out of a shared array should not be able to pass by reading every
     * element regardless of what it is.
     */
    static Map<String, Object> resourceElement(String name, double mantissa, long exponent) {
        Map<String, Object> element = new LinkedHashMap<>();
        element.put("type", GameResource.TYPE);
        element.put("name", name);
        element.put("value", bigNumber(mantissa, exponent));
        return element;
    }

    /**
     * One element of the inventory section whose {@code value} is written by the caller, so a suite can
     * store a malformed or missing one.
     */
    static Map<String, Object> resourceElementWithValue(String name, Object value) {
        Map<String, Object> element = new LinkedHashMap<>();
        element.put("type", GameResource.TYPE);
        element.put("name", name);
        element.put("value", value);
        return element;
    }

    /**
     * A player document whose {@code inventory.items.other} section holds exactly {@code section}, in
     * exactly that order.
     *
     * <p>{@code Map.of} rather than {@code LinkedHashMap} for the wrapping levels is deliberate: the
     * section list is what has an order that matters, and it is passed through by reference, so the
     * stored order is exactly the one the caller wrote. Every player built this way holds the same
     * elements in the same order unless the suite deliberately reorders them, which is the case this
     * exists for: an implementation that read the section positionally passes every suite where money
     * happens to be first and fails here.
     */
    static IDocument playerDocumentWithResources(UUID playerId, List<Map<String, Object>> section) {
        return playerDocument(playerId, "inventory", Map.of("items", Map.of("other", section)));
    }

    /**
     * A service whose {@code find} answers {@code rows}, taken exactly as handed over.
     *
     * <p>Held as handed over rather than copied into a {@code Map}: {@code Map.of} randomises
     * iteration order per JVM run, so a suite asserting row order has to hand over an order it
     * chose, which is what a {@code List} says.
     */
    static StubPlayerDataService answeringFind(Collection<IDocument> rows) {
        return new StubPlayerDataService(rows, Map.of());
    }

    /** A service whose {@code requestCachedData} answers {@code documents}. */
    static StubPlayerDataService answeringCached(Map<UUID, IDocument> documents) {
        return new StubPlayerDataService(List.of(), documents);
    }

    /**
     * Answers one collection, one set of documents, and records exactly what it was asked for.
     *
     * <p>The three per-player reads this provider must not make — {@code requestData(Player)} and
     * {@code requestData(Player, int, Duration)} — throw rather than answering. A fake that answered
     * them would let a provider regress onto the Bukkit-typed read without a single test noticing, and
     * would then quietly do a per-player cache-missing fetch on a real server, where that read is
     * what a join handler is for.
     */
    static final class StubPlayerDataService implements IPlayerDataService {

        private final Collection<IDocument> rows;
        private final Map<UUID, IDocument> cachedDocuments;
        private final StubPlayerDatabase database = new StubPlayerDatabase();

        private int cachedDataCalls;
        private int requestDataCalls;
        private final List<UUID> cachedDataRequests = new ArrayList<>();

        StubPlayerDataService(Collection<IDocument> rows, Map<UUID, IDocument> cachedDocuments) {
            this.rows = rows;
            this.cachedDocuments = cachedDocuments;
            database.rows = rows;
        }

        /** How many {@code find} calls of any overload reached the database. */
        int findCalls() {
            return database.findCalls();
        }

        int cachedDataCalls() {
            return cachedDataCalls;
        }

        /** How many of those took a {@code Player}, i.e. reached a Bukkit-typed read. */
        int requestDataCalls() {
            return requestDataCalls;
        }

        /** The ids {@code requestCachedData} was asked for, in the order it was asked. */
        List<UUID> cachedDataRequests() {
            return cachedDataRequests;
        }

        String lastCollection() {
            return database.collection;
        }

        IDocument lastQuery() {
            return database.query;
        }

        FindOptions lastFindOptions() {
            return database.options;
        }

        @Override
        public IDocument requestCachedData(UUID playerId) {
            cachedDataCalls++;
            cachedDataRequests.add(playerId);
            return cachedDocuments.get(playerId);
        }

        @Override
        public String getCollectionName() {
            return COLLECTION;
        }

        @Override
        public INoSQLDatabase getDatabase() {
            return database;
        }

        @Override
        public CompletableFuture<IDocument> requestData(Player player) {
            requestDataCalls++;
            throw new UnsupportedOperationException("A leaderboard refresh only ever holds player ids");
        }

        @Override
        public CompletableFuture<IDocument> requestData(Player player, int timeout, Duration duration) {
            requestDataCalls++;
            throw new UnsupportedOperationException("A leaderboard refresh only ever holds player ids");
        }

        // -----------------------------------------------------------------------------------
        // Everything below is never on a path under test and is inert for the reason
        // LeaderboardTestFixture's own stubs are: a stub that threw would report a failure the
        // production code never had the chance to cause.
        // -----------------------------------------------------------------------------------

        @Override
        public CompletableFuture<IDocument> requestReadonlyData(UUID playerId) {
            return CompletableFuture.completedFuture(cachedDocuments.get(playerId));
        }

        @Override
        public void updateCachedData(UUID playerId, Object data) {
        }

        @Override
        public CompletableFuture<Void> updateData(UUID playerId) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<Void> updateData(UUID playerId, int timeout, Duration duration) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<Void> updateData(UUID playerId, boolean async) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<Void> updateData(UUID playerId, boolean async, int timeout, Duration duration) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public void setCacheUpdateHandler(Function<UUID, Object> handler) {
        }

        @Override
        public Function<UUID, Object> getCacheUpdateHandler() {
            return playerId -> null;
        }

        @Override
        public void subscribeToLoad(Consumer<PlayerDataLoadEvent> listener) {
        }

        @Override
        public void unsubscribeFromLoad(Consumer<PlayerDataLoadEvent> listener) {
        }

        @Override
        public void subscribeToSave(Consumer<PlayerDataSaveEvent> listener) {
        }

        @Override
        public void unsubscribeFromSave(Consumer<PlayerDataSaveEvent> listener) {
        }

        @Override
        public void addUpdateHandler(BinaryOperator<IDocument> handler) {
        }

        @Override
        public void removeUpdateHandler(BinaryOperator<IDocument> handler) {
        }
    }

    /**
     * The database the ranking pass queries: one {@code find}, recorded whole.
     *
     * <p>Records the collection, the query document and the {@link FindOptions} separately rather
     * than only that a call happened, because the three are independent ways to get a board that
     * looks plausible and is wrong: the wrong collection ranks a copy, an unfiltered query spends
     * the whole limit on players who have no value, and an unsorted or unbounded query returns rows
     * nobody asked for.
     */
    static final class StubPlayerDatabase implements INoSQLDatabase {

        private Collection<IDocument> rows;
        private String collection;
        private IDocument query;
        private FindOptions options;
        private int findCalls;

        StubPlayerDatabase() {
        }

        int findCalls() {
            return findCalls;
        }

        @Override
        public CompletableFuture<Collection<IDocument>> find(String collection, IDocument query) {
            findCalls++;
            this.collection = collection;
            this.query = query;
            return CompletableFuture.completedFuture(rows);
        }

        @Override
        public CompletableFuture<Collection<IDocument>> find(String collection, IDocument query,
                                                             FindOptions options) {
            findCalls++;
            this.collection = collection;
            this.query = query;
            this.options = options;
            return CompletableFuture.completedFuture(rows);
        }

        @Override
        public IDocument createDocument() {
            return new MongoDocument();
        }

        // -----------------------------------------------------------------------------------
        // Everything below is never on a path under test. None of these signatures names a Bukkit
        // type, but the whole class is excluded from discovery anyway because its enclosing
        // fixture's service does.
        // -----------------------------------------------------------------------------------

        @Override
        public CompletableFuture<IDocument> findFirst(String collection, IDocument query) {
            return CompletableFuture.completedFuture(rows.iterator().next());
        }

        @Override
        public CompletableFuture<Void> connect(String connectionString) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public void disconnect() {
        }

        @Override
        public boolean isConnected() {
            return true;
        }

        @Override
        public CompletableFuture<String> insert(String collection, IDocument document) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<Collection<String>> insert(String collection, IDocument... documents) {
            return CompletableFuture.completedFuture(List.of());
        }

        @Override
        public CompletableFuture<Long> delete(String collection, IDocument query) {
            return CompletableFuture.completedFuture(0L);
        }

        @Override
        public CompletableFuture<IDocument> deleteFirst(String collection, IDocument query) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<Void> createCollection(String collection, Collection<IDatabaseField<?>> fields) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<Void> deleteCollection(String collection) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<Boolean> isCollectionExists(String collection) {
            return CompletableFuture.completedFuture(true);
        }

        @Override
        public CompletableFuture<Long> count(String collection, IDocument query) {
            return CompletableFuture.completedFuture((long) rows.size());
        }

        @Override
        public CompletableFuture<Long> bulkUpsert(String collection, List<IDocument> documents) {
            return CompletableFuture.completedFuture(0L);
        }

        @Override
        public CompletableFuture<Long> update(String collection, IDocument query, IDocument document) {
            return CompletableFuture.completedFuture(0L);
        }

        @Override
        public CompletableFuture<IDocument> updateFirst(String collection, IDocument query, IDocument document) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<IDocument> upsert(String collection, IDocument query, IDocument document) {
            return CompletableFuture.completedFuture(null);
        }
    }

}