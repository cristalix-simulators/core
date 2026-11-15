package dev.matswuuu.simulator.donate;

import com.mongodb.client.model.Indexes;
import com.mongodb.reactivestreams.client.MongoCollection;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.donate.persistence.DonateTransactionDocument;
import dev.matswuuu.simulator.mongo.MongoConfig;
import lombok.extern.slf4j.Slf4j;
import org.bson.Document;
import reactor.core.publisher.Mono;
import ru.cristalix.core.database.nosql.mongo.IMongoDatabase;

import java.util.concurrent.CompletableFuture;

/**
 * Stores billed donate transactions in the {@code <playerCollection>_donate_transactions} collection.
 */
@Slf4j
public class DonateTransactionService {

    public static final String COLLECTION_SUFFIX = "_donate_transactions";

    private final IMongoDatabase database;
    private final ConfigSupplier<MongoConfig> mongoConfig;

    public DonateTransactionService(IMongoDatabase database,
                                    ConfigSupplier<MongoConfig> mongoConfig) {
        this.database = database;
        this.mongoConfig = mongoConfig;
        init();
    }

    public void init() {
        createIndexes();
        mongoConfig.onReload(_ -> createIndexes());
    }

    private String getCollectionName() {
        return mongoConfig.get().getPlayerCollection() + COLLECTION_SUFFIX;
    }

    private MongoCollection<Document> getCollection() {
        return database.getDatabase().getCollection(getCollectionName());
    }

    public CompletableFuture<Void> createIndexes() {
        String collectionName = getCollectionName();
        return Mono.from(getCollection().createIndex(Indexes.compoundIndex(
                        Indexes.ascending("playerId"),
                        Indexes.descending("date")
                )))
                .then()
                .toFuture()
                .whenComplete((_, e) -> {
                    if (e != null) {
                        log.error("Failed to create donate transaction indexes. collection={}", collectionName, e);
                    }
                });
    }

    public CompletableFuture<Void> save(DonateTransactionDocument transaction) {
        Document document;
        try {
            document = transaction.toBson();
        } catch (RuntimeException e) {
            log.error("Failed to serialize donate transaction. transaction={}", transaction, e);
            return CompletableFuture.failedFuture(e);
        }

        return Mono.from(getCollection().insertOne(document))
                .then()
                .toFuture()
                .whenComplete((_, e) -> {
                    if (e != null) {
                        log.error("Failed to save donate transaction. transaction={}", transaction, e);
                    }
                });
    }

}
