package dev.matswuuu.simulator.donate.persistence;

import lombok.Data;
import org.bson.Document;
import ru.cristalix.core.realm.RealmId;

import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * One billed donate transaction, as stored in the donate transaction collection.
 */
@Data
public class DonateTransactionDocument {

    private UUID playerId;
    /**
     * The realm the purchase was made on, or {@code null} if the realm was not known.
     */
    private RealmId realmId;
    /**
     * The season the purchase was made in, from {@code DonateConfig#season}.
     */
    private String season;
    private String productId;
    private int quantity;
    /**
     * The price billed by the invoice, after the discount.
     */
    private int price;
    /**
     * The discount applied to the price, as a fraction: {@code 0.1} is 10% off.
     */
    private double discount;
    private DonatePaymentMethod paymentMethod;
    private int crystalsCost;
    /**
     * Coins (bonuses) charged.
     */
    private int coinsCost;
    private int visualCoinsCost;
    private Instant date;
    private DonateTransactionStatus status;
    /**
     * Description of the exception thrown when the status is {@link DonateTransactionStatus#INTERNAL_ERROR}.
     */
    private String errorMessage;

    /**
     * Written as a raw BSON document rather than through the Core API document, so {@link #date}
     * is stored as a BSON date instead of a JSON string and stays sortable and queryable.
     */
    public Document toBson() {
        Document document = new Document()
                .append("playerId", playerId.toString())
                .append("season", season)
                .append("productId", productId)
                .append("quantity", quantity)
                .append("price", price)
                .append("discount", discount)
                .append("paymentMethod", paymentMethod.name())
                .append("crystalsCost", crystalsCost)
                .append("coinsCost", coinsCost)
                .append("visualCoinsCost", visualCoinsCost)
                .append("date", Date.from(date))
                .append("status", status.name());
        if (realmId != null) {
            // The full id ("SIM-3") identifies the realm; the type ("SIM") groups realms of one kind.
            document.append("realmId", realmId.toString())
                    .append("realmType", realmId.getTypeName());
        }
        if (errorMessage != null) {
            document.append("errorMessage", errorMessage);
        }
        return document;
    }

}
