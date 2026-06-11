package dev.matswuuu.simulator.util;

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

}
