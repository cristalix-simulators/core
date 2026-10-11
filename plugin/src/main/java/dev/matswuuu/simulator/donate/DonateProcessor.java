package dev.matswuuu.simulator.donate;

import dev.matswuuu.simulator.player.SimulatorPlayer;

/**
 * Handles a subset of donate purchases.
 *
 * <p>Dispatch is two-phased via {@code DonateService#processPurchase}:
 * first every registered processor is probed with {@link #supports},
 * then {@link #process} is invoked exactly once on the first matching
 * processor after the payment has succeeded.</p>
 */
public interface DonateProcessor<T extends SimulatorPlayer, V> {

    /**
     * Checks whether this processor handles the given purchase.
     *
     * <p>Called during processor selection for every purchase, before any
     * state is mutated. Must be pure and side-effect free: only inspect
     * {@code purchaseData} (and config) and return {@code true} if this
     * processor owns the product. Do not grant items or mutate player state
     * here.</p>
     */
    boolean supports(T simulatorPlayer, PurchaseData<V> purchaseData);

    /**
     * Validates whether the purchase may proceed to billing.
     *
     * <p>Called by {@code DonateService} after a supporting processor was
     * resolved via {@link #supports} but before the invoice is billed.
     * Override to reject purchases that are currently not eligible
     * (e.g. limit reached or already owned) by returning
     * {@link PurchaseStatus#denied(String)} with a player-facing reason.
     * The default allows every purchase.</p>
     */
    default PurchaseStatus canPurchase(T simulatorPlayer, PurchaseData<V> purchaseData) {
        return PurchaseStatus.allowed();
    }

    /**
     * Grants the purchased product.
     *
     * <p>Called exactly once on the processor selected by {@link #supports},
     * after the payment has succeeded and {@code purchasedDonate} has been
     * updated. Use it to give the bought item, apply perks, expand bundles,
     * etc.</p>
     */
    default void process(T simulatorPlayer, PurchaseData<V> purchaseData) {

    }

}
