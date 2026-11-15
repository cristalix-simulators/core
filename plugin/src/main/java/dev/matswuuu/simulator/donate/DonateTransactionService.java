package dev.matswuuu.simulator.donate;

import com.mongodb.client.model.IndexModel;
import com.mongodb.client.model.Indexes;
import com.mongodb.reactivestreams.client.MongoCollection;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.donate.config.DonateConfig;
import dev.matswuuu.simulator.donate.persistence.DonateTransactionDocument;
import lombok.extern.slf4j.Slf4j;
import org.bson.Document;
import reactor.core.publisher.Mono;
import ru.cristalix.core.database.nosql.mongo.IMongoDatabase;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Stores billed donate transactions in the collection named by {@link DonateConfig#getTransactionCollection()}.
 */
@Slf4j
public class DonateTransactionService {

    private final IMongoDatabase database;
    private final ConfigSupplier<DonateConfig> donateConfig;

    public DonateTransactionService(IMongoDatabase database,
                                    ConfigSupplier<DonateConfig> donateConfig) {
        this.database = database;
        this.donateConfig = donateConfig;
        init();
    }

    private void init() {
        createIndexes();
        // The collection name can change on reload, and the new collection needs its indexes too.
        donateConfig.onReload(_ -> createIndexes());
    }

    private String getCollectionName() {
        return donateConfig.get().getTransactionCollection();
    }

    private MongoCollection<Document> getCollection() {
        return database.getDatabase().getCollection(getCollectionName());
    }

    /**
     * Indexes for statistics dashboards (Grafana) and per-player lookups.
     *
     * <p>Every dashboard query is bounded by a time range, so {@code date} is in every index. In the
     * compound ones the equality field comes first and {@code date} second, so a query that filters
     * by that field and a time range reads only matching entries. Index names are left to MongoDB:
     * creating an index with the same keys under a different name fails, and default names keep
     * this method safe to run again on an existing collection.
     */
    public CompletableFuture<Void> createIndexes() {
        String collectionName = getCollectionName();
        List<IndexModel> indexes = List.of(
                // Totals over a time range: income, transaction count, average check, top players.
                new IndexModel(Indexes.descending("date")),
                // Paid-and-granted vs internal error breakdowns and income from successful purchases only.
                new IndexModel(Indexes.compoundIndex(Indexes.ascending("status"), Indexes.descending("date"))),
                // Per-product income and sales, and dashboard filters by product.
                new IndexModel(Indexes.compoundIndex(Indexes.ascending("productId"), Indexes.descending("date"))),
                // Crystals vs coins income, and dashboard filters by payment method.
                new IndexModel(Indexes.compoundIndex(Indexes.ascending("paymentMethod"), Indexes.descending("date"))),
                // Income per season, and dashboard filters by season.
                new IndexModel(Indexes.compoundIndex(Indexes.ascending("season"), Indexes.descending("date"))),
                // Income per realm type, and dashboard filters by realm type.
                new IndexModel(Indexes.compoundIndex(Indexes.ascending("realmType"), Indexes.descending("date"))),
                // Income on a single realm.
                new IndexModel(Indexes.compoundIndex(Indexes.ascending("realmId"), Indexes.descending("date"))),
                // A single player's purchase history.
                new IndexModel(Indexes.compoundIndex(Indexes.ascending("playerId"), Indexes.descending("date")))
        );
        return Mono.from(getCollection().createIndexes(indexes))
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
