package dev.matswuuu.simulator.donate;

/**
 * Result of the pre-purchase eligibility check.
 *
 * @param errorMessage reason shown to the player when the purchase is denied, may be {@code null} when allowed
 * @param allow        whether the purchase may proceed to billing
 */
public record PurchaseStatus(String errorMessage, boolean allow) {

    public static PurchaseStatus allowed() {
        return new PurchaseStatus(null, true);
    }

    public static PurchaseStatus denied(String errorMessage) {
        return new PurchaseStatus(errorMessage, false);
    }

}
