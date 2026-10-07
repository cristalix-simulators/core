package dev.matswuuu.simulator.leaderboard;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.util.NumberUtils;

import java.util.function.Function;

public enum LeaderboardFormat {
    RAW_NUMBER(number -> String.format("%.0f", number.toDouble())),
    SHORT_NUMBER(BigNumber::getFormatted),
    NUMBER_WITH_DOT(BigNumber::getFormattedWithDots);

    private final Function<BigNumber, String> formatter;

    LeaderboardFormat(Function<BigNumber, String> formatter) {
        this.formatter = formatter;
    }

    public String format(BigNumber number) {
        return formatter.apply(number);
    }

}
