package dev.matswuuu.simulator.shop;

import dev.matswuuu.simulator.number.BigNumber;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins that {@link ShopProduct#isLimitExceeded(BigNumber, BigNumber)} scales the limit check by the number
 * of purchases, since the amount input lets a player request more than one.
 *
 * <p>The single-purchase overload is kept and delegates to the pair overload with the product's own
 * {@code quantity}, so the menu state that asks about one purchase and the purchase path that asks about
 * many read the same rule.
 */
class ShopProductLimitTest {

    private static ShopProduct product(BigNumber quantity, BigNumber limit) {
        ShopProduct product = new ShopProduct();
        product.setQuantity(quantity);
        product.setLimit(limit);
        return product;
    }

    /**
     * The single-purchase overload is what the pre-existing menu state calls, and it must still treat the
     * product's quantity as the grant of one purchase.
     */
    @Test
    void theSinglePurchaseOverloadChecksOneGrant() {
        ShopProduct product = product(new BigNumber(5), new BigNumber(10));

        assertTrue(product.isLimitExceeded(new BigNumber(9)),
                "9 already bought plus a 5 grant is 14, which is past a limit of 10");
        assertFalse(product.isLimitExceeded(new BigNumber(5)),
                "5 already bought plus 5 is exactly the limit and must stay allowed");
    }

    /**
     * The pair overload takes the total grant of the whole request: the amount input's value multiplied by
     * the product's quantity, which the caller computes because the amount is not a field of the product.
     */
    @Test
    void aMultiPurchaseCheckUsesTheTotalQuantity() {
        ShopProduct product = product(new BigNumber(5), new BigNumber(100));

        assertTrue(product.isLimitExceeded(new BigNumber(90), new BigNumber(15)),
                "90 already bought plus three 5-unit grants is 105, which is past a limit of 100");
        assertFalse(product.isLimitExceeded(new BigNumber(85), new BigNumber(15)),
                "85 already bought plus 15 is exactly the limit and must stay allowed");
    }

    /**
     * A limit that is not positive means unlimited, and the check must not count the purchases against it —
     * the configured default is {@code -1}, so this is the common case rather than an edge one.
     */
    @Test
    void aNonPositiveLimitIsUnlimited() {
        ShopProduct product = product(new BigNumber(5), new BigNumber(-1));

        assertFalse(product.isLimitExceeded(new BigNumber(1_000_000), new BigNumber(1_000_000)),
                "a limit of -1 means no limit, no matter how much has been bought or requested");
    }
}
