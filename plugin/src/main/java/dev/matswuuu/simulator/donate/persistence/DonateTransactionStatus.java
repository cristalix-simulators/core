package dev.matswuuu.simulator.donate.persistence;

/**
 * Outcome of a billed donate transaction. The player has already paid in both cases; the status
 * records whether the purchase was then granted.
 */
public enum DonateTransactionStatus {

    /**
     * The purchase was granted to the player.
     */
    SUCCESS,
    /**
     * Granting the purchase threw, so the player paid without receiving it.
     */
    INTERNAL_ERROR

}
