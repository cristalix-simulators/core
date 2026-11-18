package dev.matswuuu.simulator.util;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.experimental.UtilityClass;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;

@UtilityClass
public class NumberUtils {

    /**
     * Slack added to a discounted price before it is floored.
     *
     * <p>A discounted price is billed in whole units, so the fractional part has to be dropped rather
     * than rounded away — charging a player more than the menu quoted is the one rounding direction
     * that must never happen. Flooring a raw {@code double} product is not enough on its own,
     * because the product routinely lands a fraction of an ulp below the exact value it represents:
     * {@code 995 * (1 - 0.8)} is {@code 198.99999999999994}, not {@code 199}, and flooring that
     * charges 198 for a 199 purchase.
     *
     * <p>So the exact real-number result is nudged up by this much before the floor, which recovers
     * every value the arithmetic lost to representation error and cannot promote a genuine fraction:
     * the slack is seven orders of magnitude below the hundredth of a unit that any real price can
     * carry. It is sized against {@link BigNumber}, whose {@code normalize()} divides the mantissa by
     * ten in a loop and so can lose up to one ulp of the mantissa — a few times 1e-12 at the
     * {@code @Max(20_000)} ceiling on a donate product price.
     */
    private static final double PRICE_ROUNDING_SLACK = 1e-9;

    private final DecimalFormat DECIMAL_FORMAT = new DecimalFormat("#.##");
    private final DecimalFormat DOT_FORMAT;

    static {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setGroupingSeparator('.');
        DOT_FORMAT = new DecimalFormat("#,###", symbols);
    }

    public double prettyRound(double value) {
        double rounded = Math.round(value);
        double epsilon = 1e-4;
        if (Math.abs(value - rounded) < epsilon) {
            return rounded;
        }
        return value;
    }

    public String prettyFormat(double value) {
        double rounded = prettyRound(value);
        return DECIMAL_FORMAT.format(rounded);
    }

    public String formatWithDot(double value) {
        double rounded = prettyRound(value);
        return DOT_FORMAT.format(rounded);
    }

    /**
     * The one discounted-price formula, in whole units.
     *
     * <p>Computed on the {@code double} it is handed rather than through {@link BigNumber}: a
     * {@code BigNumber} keeps a value as a normalised mantissa/exponent pair, and neither
     * {@code normalize()} nor {@code toDouble()} can hand back an exact integer — {@code new
     * BigNumber(199).toDouble()} is {@code 198.99999999999997}, and a truncating {@code toInt()} on
     * that reports 198. Flooring a plain {@code double} cannot lose the integer that way.
     *
     * <p>This is the amount a player is charged, which is why it is also what {@link
     * #formatPrice(String, int, double)} displays: a client that computes its own price from the same
     * discount is quoting the invoice rather than approximating it.
     */
    public int getDiscountedPrice(int price, double discount) {
        return (int) Math.floor(price * (1 - discount) + PRICE_ROUNDING_SLACK);
    }

    /**
     * {@link #getDiscountedPrice(int, double)} for a price that need not fit in an {@code int}.
     *
     * <p>The same floor, then through {@code toDouble()} once more — so the value is exact to within
     * {@link BigNumber}'s representation, which is all a game-resource price displayed with a
     * magnitude suffix can ask for. Callers that bill or compare a balance against the result want
     * {@link #getDiscountedPrice(int, double)} instead.
     */
    public BigNumber getDiscountedPrice(BigNumber price, double discount) {
        return new BigNumber(Math.floor(price.toDouble() * (1 - discount) + PRICE_ROUNDING_SLACK));
    }

    public String formatPrice(String emoji, BigNumber price, double discount) {
        if (discount > 0) {
            BigNumber discountPrice = getDiscountedPrice(price, discount);
            return String.format("%s§7§m%s§r %s", emoji, price.getFormatted(), discountPrice.getFormatted());
        } else {
            return String.format("%s%s", emoji, price.getFormatted());
        }
    }

    /**
     * {@link #formatPrice(String, BigNumber, double)} for a price that fits in an {@code int}.
     *
     * <p>The discounted half is rendered straight from {@link #getDiscountedPrice(int, double)}
     * instead of being routed back through a {@link BigNumber}, so the quoted amount is the same
     * computation the invoice uses rather than a second one that agrees with it only while the
     * arithmetic happens to stay exact. Printing it with {@code %d} keeps it that way: the displayed
     * digits are the billed integer, with no formatting step in between that could round it again.
     */
    public String formatPrice(String emoji, int price, double discount) {
        String original = new BigNumber(price).getFormatted();
        if (discount > 0) {
            return String.format("%s§7§m%s§r %d", emoji, original, getDiscountedPrice(price, discount));
        } else {
            return String.format("%s%s", emoji, original);
        }
    }

    public String formatPrice(int price, double discount) {
        return formatPrice("\uE03A", price, discount);
    }

    public String toRoman(int number) {
        if (!isRoman(number)) {
            throw new IllegalArgumentException(String.format("Invalid number '%s'. Must be between 1 and 3999", number));
        }
        int[] values = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
        String[] symbols = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            while (number >= values[i]) {
                sb.append(symbols[i]);
                number -= values[i];
            }
        }
        return sb.toString();
    }

    public boolean isRoman(int number) {
        return number >= 1 && number <= 3999;
    }

    public String formatPercent(double value) {
        return String.valueOf(Math.round(value * 100));
    }

    public double round(double value, int places) {
        double multiplier = Math.pow(10, places);
        return Math.round(value * multiplier) / multiplier;
    }

}
