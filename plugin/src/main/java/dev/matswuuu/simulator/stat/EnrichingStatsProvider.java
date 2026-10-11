package dev.matswuuu.simulator.stat;

import dev.matswuuu.simulator.stat.range.StatRangeSet;

import java.util.Collection;
import java.util.Collections;

public interface EnrichingStatsProvider {

    default Collection<Stat> getStats() {
        return Collections.emptySet();
    }

    default Collection<StatRangeSet> getStatRanges() {
        return Collections.emptySet();
    }

}
