package dev.matswuuu.simulator.stat;

import lombok.Data;

import java.lang.reflect.Field;

@Data
public abstract class StatDocument {

    private String name;

    public static StatDocument from(Stat stat) {
        if (stat instanceof FlatStat flatStat) {
            return FlatStatDocument.from(flatStat);
        }
        if (stat instanceof PercentStat percentStat) {
            return PercentStatDocument.from(percentStat);
        }

        throw new IllegalArgumentException("Unsupported stat type: " + stat.getClass().getName());
    }

    public static Stat to(StatDocument document) {
        if (document instanceof FlatStatDocument flatStatDocument) {
            return FlatStatDocument.to(flatStatDocument);
        }
        if (document instanceof PercentStatDocument percentStatDocument) {
            return PercentStatDocument.to(percentStatDocument);
        }

        throw new IllegalArgumentException("Unsupported stat document type: " + document.getClass().getName());
    }

    protected static double readValue(Stat stat) {
        try {
            Field field = stat.getClass().getDeclaredField("value");
            field.setAccessible(true);
            return field.getDouble(stat);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            throw new IllegalArgumentException("Cannot read stat value: " + stat.getClass().getName(), e);
        }
    }

    protected static void writeValue(Stat stat, double value) {
        try {
            Field field = stat.getClass().getDeclaredField("value");
            field.setAccessible(true);
            field.setDouble(stat, value);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            throw new IllegalArgumentException("Cannot write stat value: " + stat.getClass().getName(), e);
        }
    }

}
