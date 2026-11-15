package dev.matswuuu.simulator.donate.persistence;

import ru.cristalix.core.invoice.TransactionResult;

/**
 * The currency the player paid for a donate transaction with.
 */
public enum DonatePaymentMethod {

    CRYSTALS,
    COINS,
    /**
     * Paid partly with crystals and partly with coins.
     */
    MIXED,
    /**
     * Nothing was charged, or the billing service sent no cost breakdown.
     */
    NONE;

    /**
     * Derives the payment method from the costs billed by the invoice service. Bonuses and visual
     * coins both count as coins.
     */
    public static DonatePaymentMethod of(TransactionResult transactionResult) {
        if (transactionResult == null) {
            return NONE;
        }

        boolean crystals = transactionResult.getCrystalsCost() > 0;
        boolean coins = transactionResult.getBonusesCost() > 0 || transactionResult.getVisualCoinsCost() > 0;
        if (crystals && coins) {
            return MIXED;
        }
        if (crystals) {
            return CRYSTALS;
        }
        if (coins) {
            return COINS;
        }
        return NONE;
    }

}
