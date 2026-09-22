package dev.matswuuu.simulator.util;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.experimental.UtilityClass;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;

@UtilityClass
public class NumberUtils {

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

    public BigNumber getDiscountedPrice(BigNumber price, double discount) {
        return price.copy().multiply(1 - discount);
    }

    public int getDiscountedPrice(int price, double discount) {
        return getDiscountedPrice(new BigNumber(price), discount).toInt();
    }

    public String formatPrice(String emoji, BigNumber price, double discount) {
        if (discount > 0) {
            BigNumber discountPrice = price.copy().subtract(price.copy().multiply(discount)).floor();
            return String.format("%s§7§m%s§r %s", emoji, price.getFormatted(), discountPrice.getFormatted());
        } else {
            return String.format("%s%s", emoji, price.getFormatted());
        }
    }

    public String formatPrice(String emoji, int price, double discount) {
        return formatPrice(emoji, new BigNumber(price), discount);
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

}
