package dev.matswuuu.simulator.donate;

import dev.matswuuu.simulator.donate.config.DonateConfig;
import dev.matswuuu.simulator.donate.config.DonateProductProperties;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.NumberUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.cristalix.core.invoice.BalanceData;
import ru.cristalix.core.invoice.TransactionCategory;

import java.util.HashSet;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins that the price {@link DonateService} bills is the price the client quoted.
 *
 * <p>{@code getPrice} used to read {@code price - (int) (price * discount)}. That truncates the
 * <em>discount</em> rather than the result, which rounds the discount down and the price up by up to a
 * unit, so it disagreed with the menu for nearly every price and discount: a 199 crystal product at
 * 10% off quoted 179 on screen and billed 180. It also went through no helper of its own, so there
 * was nothing tying it to the arithmetic the client runs — two independent formulas that happened to
 * be near each other.
 *
 * <p>Every case here asserts against {@link NumberUtils#getDiscountedPrice(int, double)}, which is
 * what {@code DonateModal} computes its displayed price from, rather than against a literal. A literal
 * would pin today's answer without pinning the property that matters, and would go stale the first
 * time the rounding is retuned.
 *
 * <p>The prices are the {@code aura0} lootbox ones, which are not tidy: {@code aura0} costs 199 at
 * x1, 597 at x3 and 995 at x5, and each normalises to a {@code BigNumber} whose {@code toDouble()} is
 * a hair off its exact value — below for 199 and 995, above for 597. Round prices would not exercise
 * that at all.
 */
class DonatePriceTest {

    private static final UUID PLAYER_ID = UUID.randomUUID();

    private static final int AURA_PRICE = 199;
    private static final int AURA_PRICE_X3 = 597;
    private static final int AURA_PRICE_X5 = 995;

    private DonateTestFixture.TestPlayer player;

    @BeforeEach
    void setUp() {
        player = new DonateTestFixture.TestPlayer(PLAYER_ID);
    }

    /**
     * With no coupon and no global discount the invoice is the configured price. Worth its own case
     * because it is the one discount where the old formula happened to be right, so a suite that only
     * priced discounted products could not tell a correct formula from one that overcharges by
     * rounding.
     */
    @Test
    void withoutACoupon_theInvoiceIsTheConfiguredPrice() {
        DonateService donateService = serviceWithCoupon(0);

        assertEquals(AURA_PRICE, donateService.getPrice(player, AURA_PRICE),
                "199 crystals with no discount must be billed as 199, not 198");
        assertEquals(AURA_PRICE_X5, donateService.getPrice(player, AURA_PRICE_X5),
                "995 crystals with no discount must be billed as 995, not 994");
    }

    /**
     * The reported bug. The old {@code price - (int) (price * discount)} truncated 19.9 to 19 and
     * billed 180, while every screen the player had just looked at said 179 — the invoice was the
     * only place the extra unit existed. The direction of the error is the whole point, so it is
     * asserted alongside the value: a fix that rounded the other way would also pass a bare
     * "equals 179" if it happened to land there.
     */
    @Test
    void theInvoiceNeverChargesMoreThanTheQuotedPrice() {
        for (int percent = 1; percent <= 95; percent++) {
            DonateService donateService = serviceWithCoupon(percent);

            int invoiced = donateService.getPrice(player, AURA_PRICE);
            int quoted = NumberUtils.getDiscountedPrice(AURA_PRICE, percent / 100D);

            assertEquals(quoted, invoiced, "199 at " + percent + "% off must be billed the quoted " + quoted);
            assertTrue(invoiced <= NumberUtils.getDiscountedPrice(AURA_PRICE, 0.0),
                    "199 at " + percent + "% off must never cost more than the undiscounted 199");
        }
    }

    /**
     * Sweeps all three configured prices across every whole percent, which is where the two
     * independent formulas used to come apart: they disagreed on 199 with no discount and on 995 at
     * 80%, the first because {@code BigNumber} loses the integer and the second because
     * {@code 995 * (1 - 0.8)} is {@code 198.99999999999994} rather than {@code 199}. A sweep rather
     * than a chosen case, so a fix that happens to repair one price is caught by the others.
     */
    @Test
    void theInvoiceMatchesTheQuotedPriceForEveryPriceAndDiscount() {
        int[] prices = {AURA_PRICE, AURA_PRICE_X3, AURA_PRICE_X5};
        for (int price : prices) {
            for (int percent = 0; percent <= 100; percent++) {
                DonateService donateService = serviceWithCoupon(percent);

                assertEquals(NumberUtils.getDiscountedPrice(price, percent / 100D),
                        donateService.getPrice(player, price),
                        "the invoice must equal the quoted price for " + price + " at " + percent + "% off");
            }
        }
    }

    /**
     * The product-scoped overload has to reach the same number as the price-scoped one, or a purchase
     * made through {@code BuyDonateProductPayload} would be priced by a different route than the one
     * the screen quoted. Registered here rather than reached through config so the case reads as the
     * arithmetic contract it is.
     */
    @Test
    void theProductOverloadAgreesWithThePriceOverload() {
        DonateService donateService = serviceWithCoupon(10);
        DonateProductProperties product = new DonateProductProperties();
        product.setId("loot-box-aura0");
        product.setCategory(TransactionCategory.LOOT_BOX);
        product.setHumanDescription("Кейс \"Aura\"");
        product.setPrice(Map.of(1, AURA_PRICE, 3, AURA_PRICE_X3, 5, AURA_PRICE_X5));
        donateService.registerProduct(product);

        assertEquals(AURA_PRICE, donateService.getOriginalPrice("loot-box-aura0", 1),
                "the configured price must be readable without a discount applied");
        assertEquals(NumberUtils.getDiscountedPrice(AURA_PRICE, 0.10),
                donateService.getPrice(player, "loot-box-aura0", 1),
                "buying the product must be priced the same way the screen quoted it");
        assertEquals(NumberUtils.getDiscountedPrice(AURA_PRICE_X5, 0.10),
                donateService.getPrice(player, "loot-box-aura0", 5),
                "the x5 bundle must be priced off its own configured price");
    }

    /**
     * A {@link BalanceData} is only a constructor argument here: {@code getPrice} reads no balance, and
     * supplying a real one rather than {@code null} means a suite that one day does reach the balance
     * path fails on something real instead of on an {@code NullPointerException} it cannot read.
     *
     * <p>{@code DonateConfig#products} is declared without an initialiser, so a bare config hands
     * {@code getProduct} a {@code null} set to stream — the registered runtime products are only
     * reachable through that stream, so the product-scoped case needs an empty one to read them from.
     */
    private DonateService serviceWithCoupon(int discountPercent) {
        BalanceData balance = DonateTestFixture.balance(1, 0, 0, 0, 0);
        DonateConfig config = new DonateConfig();
        config.setProducts(new HashSet<>());
        return new DonateService(new DonateTestFixture.StubInvoiceService(balance),
                new DonateTestFixture.StubCouponsService(discountPercent),
                DonateTestFixture.config(config));
    }
}