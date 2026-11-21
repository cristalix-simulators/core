package dev.matswuuu.simulator.leaderboard.provider;

import com.mongodb.client.model.Projections;
import org.bson.Document;
import reactor.core.publisher.Flux;
import ru.cristalix.core.database.document.IDocument;
import ru.cristalix.core.database.nosql.INoSQLDatabase;
import ru.cristalix.core.database.nosql.mongo.MongoDatabase;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Reads player documents for a Java-side ranking pass, fetching only the fields the board renders.
 *
 * <p><b>Why this exists.</b> The {@code bigNumber} branch of {@link PlayerLeaderboardDataProvider}
 * and every pass of {@link PlayerResourceLeaderboardDataProvider} cannot be bounded by the database,
 * so they read every matching player document. Through {@link INoSQLDatabase#find} that meant the
 * <em>whole</em> document: Core API's {@code FindOptions} has no projection, and a player document
 * carries the game's entire persisted state (on the alien simulator about 1 MB each, mostly the mine's
 * ore list). A heap dump taken under load showed two such refreshes in flight holding 82% of the
 * heap — 472 documents each, every one of them alive at once as BSON, as a JSON string, as a Gson
 * tree and as a {@code MongoDocument}, all to read one number per player.
 *
 * <p><b>What it does instead.</b> When the player database is Core API's {@link MongoDatabase}, the
 * query goes through the underlying driver with a projection of {@code id} plus the given paths, and
 * each row is converted with {@link MongoDatabase#fromDocument}, the same conversion Core API's own
 * {@code find} uses, so the rows have exactly the shape the providers already read. The rest of each
 * document never leaves Mongo.
 *
 * <p>Any other database falls back to the unprojected {@link INoSQLDatabase#find}: correct, just as
 * expensive as before.
 *
 * <p>Only the fetch changes. Filtering and ranking stay with the callers, so the board's order is
 * decided by exactly the code that decided it before.
 */
final class PlayerDocumentQuery {

    /**
     * The player's own id, which every ranking pass needs to attribute a row.
     */
    static final String PLAYER_ID_FIELD = "id";

    private PlayerDocumentQuery() {
    }

    /**
     * The documents matching {@code query}, each holding at most {@code id} and {@code fields}.
     *
     * <p>A field is a dotted path, and Mongo's projection keeps the whole sub-tree under it, which is
     * what a {@code {mantissa, exponent}} value or an inventory section array needs.
     */
    static CompletableFuture<Collection<IDocument>> find(INoSQLDatabase database,
                                                         String collection,
                                                         IDocument query,
                                                         Collection<String> fields) {
        if (!(database instanceof MongoDatabase mongo)) {
            return database.find(collection, query);
        }

        List<String> projected = new ArrayList<>(withoutOverlaps(fields));
        Document filter = mongo.toDocument(query);

        return Flux.from(mongo.getDatabase()
                        .getCollection(collection)
                        .find(filter)
                        .projection(Projections.include(projected)))
                .map(mongo::fromDocument)
                .collectList()
                .<Collection<IDocument>>map(rows -> rows)
                .toFuture();
    }

    /**
     * {@code id} plus {@code fields}, with no path that sits inside another one.
     *
     * <p>Mongo rejects a projection naming both {@code a} and {@code a.b} with a path collision, and
     * a board can legitimately declare both, for example a resource board whose columns all read
     * {@code inventory.items.other}, or two columns where one path is the parent of the other.
     * Keeping only the outer path loses nothing, because the projection already carries its whole
     * sub-tree.
     */
    private static Collection<String> withoutOverlaps(Collection<String> fields) {
        LinkedHashSet<String> all = new LinkedHashSet<>();
        all.add(PLAYER_ID_FIELD);
        for (String field : fields) {
            if (field != null && !field.isBlank()) {
                all.add(field);
            }
        }

        List<String> kept = new ArrayList<>(all.size());
        for (String field : all) {
            boolean covered = false;
            for (String other : all) {
                if (!other.equals(field) && field.startsWith(other + ".")) {
                    covered = true;
                    break;
                }
            }
            if (!covered) {
                kept.add(field);
            }
        }
        return kept;
    }

}
