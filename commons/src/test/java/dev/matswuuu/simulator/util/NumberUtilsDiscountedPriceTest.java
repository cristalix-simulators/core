package dev.matswuuu.simulator.util;

import dev.matswuuu.simulator.number.BigNumber;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pins that the discounted price is a whole number a player can be charged, and that the two client
 * screens quoting it read the same one.
 *
 * <p>Three different formulas used to answer "what does this cost": {@code NumberUtils} multiplied
 * and truncated, {@code NumberUtils#formatPrice} subtracted the discount and floored, and
 * {@code DonateService#getPrice} truncated the discount itself. They disagreed by a unit often enough
 * to matter — the lootbox {@code aura0} product costs 199, and with no discount the lootbox menu
 * quoted 199 while {@link #getDiscountedPrice(int, double)} answered 198, because
 * {@code BigNumber.normalize()} divides the mantissa by ten in a loop, so
 * {@code new BigNumber(199).toDouble()} is {@code 198.99999999999997} and a truncating
 * {@code toInt()} reads that as 198.
 *
 * <p>Those prices are the ones this suite asserts against rather than round numbers, because a round
 * price is the one case where the mantissa lands back on itself: {@code new BigNumber(100).toDouble()}
 * is exactly {@code 100.0}, so a whole suite of tidy prices would pass against the broken formula.
 */
class NumberUtilsDiscountedPriceTest {

    /**
     * The {@code aura0} lootbox prices as configured ({@code simulator.donate.prices.aura-loot-box}),
     * picked because each one loses a different amount in {@code BigNumber}'s representation: 199 and
     * 995 normalise <em>below</em> their exact value and 597 slightly above it, so a suite built on
     * any one of them alone only covers half the failure.
     */
    private static final int AURA_PRICE = 199;
    private static final int AURA_PRICE_X3 = 597;
    private static final int AURA_PRICE_X5 = 995;

    private static final String EMOJI = "\uE03A";

    /**
     * The reported symptom. With no discount the whole price is the final price, and the only thing
     * standing between {@code 199} and {@code 198} is that {@code toDouble()} is a hair under it.
     */
    @Test
    void withoutDiscount_thePriceIsUnchanged() {
        assertEquals(AURA_PRICE, NumberUtils.getDiscountedPrice(AURA_PRICE, 0.0),
                "an undiscounted price must be its own final price");
        assertEquals(AURA_PRICE_X5, NumberUtils.getDiscountedPrice(AURA_PRICE_X5, 0.0),
                "995 normalises below its exact value, so it is the case a truncating toInt() loses");
    }

    /**
     * 995 at 80% off is 199 exactly, and {@code 995 * (1 - 0.8)} is {@code 198.99999999999994} rather
     * than {@code 199} — the discounted amount is computed the other way round from the 199 case
     * above, so the two together pin that the slack is applied after the multiplication rather than
     * worked around in the one place that happened to be observed.
     */
    @Test
    void aPriceThatLandsOnAWholeUnitIsNotRoundedDown() {
        assertEquals(199, NumberUtils.getDiscountedPrice(AURA_PRICE_X5, 0.8),
                "995 at 80% off is exactly 199 and must not be floored to 198");
    }

    /**
     * A genuine fraction is still dropped rather than rounded up: rounding a discounted price to the
     * nearest unit is how a shop ends up charging a player more than it quoted, so 199 at 10% off has
     * to land on 179 and not 179.1 rounding to anything else.
     */
    @Test
    void aGenuineFractionIsFlooredNotRoundedUp() {
        assertEquals(179, NumberUtils.getDiscountedPrice(AURA_PRICE, 0.1),
                "199 at 10% off is 179.1 and must be floored to 179, never rounded up to 180");
        assertEquals(537, NumberUtils.getDiscountedPrice(AURA_PRICE_X3, 0.1),
                "597 at 10% off is 537.3 and must be floored to 537");
    }

    /**
     * The whole point of the shared helper: the amount a screen quotes and the amount the invoice
     * bills are the same computation. They used to be two — {@code getDiscountedPrice} truncated a
     * {@code BigNumber}, {@code formatPrice} floored a subtracted one — which disagreed on 199 with no
     * discount and on 995 at 80%, so the lootbox menu and the donation modal quoted different numbers
     * for one product.
     */
    @Test
    void theQuotedPriceIsTheDiscountedPrice() {
        int[] prices = {AURA_PRICE, AURA_PRICE_X3, AURA_PRICE_X5};
        for (int price : prices) {
            for (int percent = 0; percent <= 100; percent++) {
                double discount = percent / 100D;

                assertEquals(NumberUtils.getDiscountedPrice(price, discount),
                        quotedPrice(price, discount),
                        "the quoted price must be the discounted price for " + price + " at " + percent + "% off");
            }
        }
    }

    /**
     * {@link #quotedPrice(int, double)} parses the trailing number back out of the formatted string.
     * {@code formatPrice} renders the discounted half with {@code %d} from the same int the invoice
     * reads, so this is a plain parse rather than a second thing to keep in sync — and it is the parse
     * that fails if that ever stops being true, which a direct assertion on the helper would not
     * catch.
     */
    private int quotedPrice(int price, double discount) {
        String formatted = NumberUtils.formatPrice(EMOJI, price, discount);
        String afterEmoji = formatted.substring(formatted.indexOf(EMOJI) + EMOJI.length());
        // The discounted half is the last whitespace-separated token: the discounted branch ends in
        // "§r <amount>", and the undiscounted one is the bare price with no separator at all.
        String[] tokens = afterEmoji.split("\\s+");
        return Integer.parseInt(tokens[tokens.length - 1]);
    }
}