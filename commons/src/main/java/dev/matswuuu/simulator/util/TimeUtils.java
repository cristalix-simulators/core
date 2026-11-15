package dev.matswuuu.simulator.util;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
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
                .format(DATE_FORMATTER);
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

        Object[] units = new Object[6];
        units[0] = unitPayload(years, SimulatorI18n.TIME_YEARS);
        units[1] = unitPayload(months, SimulatorI18n.TIME_MONTHS);
        units[2] = unitPayload(days, SimulatorI18n.TIME_DAYS);
        units[3] = unitPayload(hours, SimulatorI18n.TIME_HOURS);
        units[4] = unitPayload(minutes, SimulatorI18n.TIME_MINUTES);

        if (decimalPlaces == 0) {
            units[5] = unitPayload(seconds, SimulatorI18n.TIME_SECONDS);
        } else {
            long wholeSeconds = unit.toSeconds(value);
            long remainder = value - unit.convert(wholeSeconds, TimeUnit.SECONDS);
            long remainderNanos = unit.toNanos(remainder);

            BigDecimal preciseSeconds = BigDecimal.valueOf(seconds)
                    .add(BigDecimal.valueOf(remainderNanos, 9))
                    .setScale(decimalPlaces, RoundingMode.HALF_UP);

            units[5] = preciseSeconds.signum() > 0
                    ? SimulatorI18n.of(SimulatorI18n.TIME_SECONDS, preciseSeconds.toPlainString())
                    : SimulatorI18n.of(SimulatorI18n.TIME_NONE);
        }

        return SimulatorI18n.of(SimulatorI18n.TIME_DURATION, units);
    }

    /**
     * Formats the time as a clock, the way a countdown shows it: {@code mm:ss}, or {@code h:mm:ss}
     * from an hour up. A negative time shows as {@code 00:00}.
     */
    public static String formatClock(Duration duration) {
        return formatClock(TimeUnit.MILLISECONDS, duration.toMillis());
    }

    /**
     * Formats the time as a clock, the way a countdown shows it: {@code mm:ss}, or {@code h:mm:ss}
     * from an hour up. A negative time shows as {@code 00:00}.
     */
    public static String formatClock(TimeUnit unit, long value) {
        long totalSeconds = Math.max(0, unit.toSeconds(value));
        long hours = totalSeconds / SECONDS_IN_HOUR;
        long minutes = totalSeconds % SECONDS_IN_HOUR / SECONDS_IN_MINUTE;
        long seconds = totalSeconds % SECONDS_IN_MINUTE;
        return hours > 0
                ? String.format("%d:%02d:%02d", hours, minutes, seconds)
                : String.format("%02d:%02d", minutes, seconds);
    }

    public static String formatDurationAs(Duration duration, TimeUnit targetUnit) {
        return formatDurationAs(TimeUnit.MILLISECONDS, duration.toMillis(), targetUnit);
    }

    public static String formatDurationAs(TimeUnit unit, long value, TimeUnit targetUnit) {
        return SimulatorI18n.of(unitKey(targetUnit), targetUnit.convert(value, unit));
    }

    private static String unitKey(TimeUnit unit) {
        switch (unit) {
            case MILLISECONDS:
                return SimulatorI18n.TIME_MILLIS;
            case SECONDS:
                return SimulatorI18n.TIME_SECONDS;
            case MINUTES:
                return SimulatorI18n.TIME_MINUTES;
            case HOURS:
                return SimulatorI18n.TIME_HOURS;
            case DAYS:
                return SimulatorI18n.TIME_DAYS;
            default:
                throw new IllegalArgumentException("Unsupported target unit: " + unit);
        }
    }

    private static String unitPayload(long value, String key) {
        return value > 0
                ? SimulatorI18n.of(key, value)
                : SimulatorI18n.of(SimulatorI18n.TIME_NONE);
    }

    public static long toTicks(Duration duration) {
        return duration.toMillis() / 50;
    }

    public static long toTicks(TimeUnit unit, long value) {
        return unit.toMillis(value) / 50;
    }

}