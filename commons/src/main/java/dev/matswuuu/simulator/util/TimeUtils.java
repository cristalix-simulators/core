package dev.matswuuu.simulator.util;

import lombok.experimental.UtilityClass;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

@UtilityClass
public final class TimeUtils {

    private static final long SECONDS_IN_MINUTE = 60;
    private static final long SECONDS_IN_HOUR = 3600;
    private static final long SECONDS_IN_DAY = 86400;
    private static final long SECONDS_IN_MONTH = 30 * SECONDS_IN_DAY;
    private static final long SECONDS_IN_YEAR = 365 * SECONDS_IN_DAY;
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final ZoneId DATE_ZONE = ZoneId.of("Europe/Moscow");

    public static String formatMoscowDate(long epochMillis) {
        return Instant.ofEpochMilli(epochMillis)
                .atZone(DATE_ZONE)
                .format(DATE_FORMATTER) + " МСК";
    }

    public static String formatDuration(Duration duration) {
        return formatDuration(TimeUnit.MILLISECONDS, duration.toMillis());
    }

    public static String formatDuration(TimeUnit unit, long value) {
        return formatDurationPrecise(unit, value, 0);
    }

    public static String formatDurationPrecise(TimeUnit unit, long value, int decimalPlaces) {
        if (decimalPlaces < 0) {
            throw new IllegalArgumentException("decimalPlaces cannot be negative");
        }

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

        appendUnit(sb, years, "г");
        appendUnit(sb, months, "мес");
        appendUnit(sb, days, "д");
        appendUnit(sb, hours, "ч");
        appendUnit(sb, minutes, "мин");

        if (decimalPlaces == 0) {
            appendUnit(sb, seconds, "сек");
        } else {
            long wholeSeconds = unit.toSeconds(value);
            long remainder = value - unit.convert(wholeSeconds, TimeUnit.SECONDS);
            long remainderNanos = unit.toNanos(remainder);

            BigDecimal preciseSeconds = BigDecimal.valueOf(seconds)
                    .add(BigDecimal.valueOf(remainderNanos, 9))
                    .setScale(decimalPlaces, RoundingMode.HALF_UP);

            if (preciseSeconds.signum() > 0) {
                sb.append(preciseSeconds.toPlainString()).append("сек ");
            }
        }

        return sb.toString().trim();
    }

    private static void appendUnit(StringBuilder sb, long value, String suffix) {
        if (value > 0) {
            sb.append(value).append(suffix).append(" ");
        }
    }
}