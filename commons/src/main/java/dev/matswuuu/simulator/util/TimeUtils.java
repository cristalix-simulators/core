package dev.matswuuu.simulator.util;

import lombok.experimental.UtilityClass;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@UtilityClass
public final class TimeUtils {

    private static final long SECONDS_IN_MINUTE = 60;
    private static final long SECONDS_IN_HOUR = 3600;
    private static final long SECONDS_IN_DAY = 86400;
    private static final long SECONDS_IN_MONTH = 30 * SECONDS_IN_DAY;
    private static final long SECONDS_IN_YEAR = 365 * SECONDS_IN_DAY;

    public static String formatDuration(Duration duration) {
        return formatDuration(TimeUnit.MILLISECONDS, duration.toMillis());
    }

    public static String formatDuration(TimeUnit unit, long value) {
        long totalSeconds = unit.toSeconds(value);

        long years = totalSeconds / SECONDS_IN_YEAR;
        totalSeconds %= SECONDS_IN_YEAR;

        long months = totalSeconds / SECONDS_IN_MONTH;
        totalSeconds %= SECONDS_IN_MONTH;

        long days = totalSeconds / SECONDS_IN_DAY;
        totalSeconds %= SECONDS_IN_DAY;

        long hours = totalSeconds / SECONDS_IN_HOUR;
        totalSeconds %= SECONDS_IN_HOUR;

        long minutes = totalSeconds / SECONDS_IN_MINUTE;
        long seconds = totalSeconds % SECONDS_IN_MINUTE;

        StringBuilder sb = new StringBuilder();

        if (years > 0) {
            sb.append(years).append("г ");
        }
        if (months > 0) {
            sb.append(months).append("мес ");
        }
        if (days > 0) {
            sb.append(days).append("д ");
        }
        if (hours > 0) {
            sb.append(hours).append("ч ");
        }
        if (minutes > 0) {
            sb.append(minutes).append("мин ");
        }
        if (seconds > 0) {
            sb.append(seconds).append("сек ");
        }

        return sb.toString().trim();
    }

}
