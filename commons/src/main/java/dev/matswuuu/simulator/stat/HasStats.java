package dev.matswuuu.simulator.stat;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public interface HasStats {

    Collection<Stat> getStats();

    /**
     * The stats this object actually keeps, with nothing {@link #getStats()} derives from them.
     *
     * <p>{@link #getStats()} is free to answer with a derived view - copies carrying a bonus, for
     * instance - so writing to what it returns is writing to a temporary. Enrichment fills the
     * config-derived fields of a stat ({@code displayName}, {@code textureDisplay}), and it has to
     * land on the stats that survive a reload, so it targets this instead.
     *
     * <p>Implementations that separate the two should expose the stored stats unmodifiable: callers
     * here only need to fill in a stat, not to add or drop one. An implementation whose
     * {@link #getStats()} already hands back the live set needs no override.
     */
    default Collection<Stat> getRawStats() {
        return getStats();
    }

    default List<String> getDisplayStats() {
        return getStats().stream()
                .sorted(Comparator.comparing(Stat::getName))
                .map(Stat::getWithName)
                .collect(Collectors.toList());
    }

}
