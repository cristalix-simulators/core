package dev.matswuuu.simulator.stat;

import dev.matswuuu.simulator.stat.range.StatRange;
import dev.matswuuu.simulator.stat.range.StatRangeSet;

import java.util.List;
import java.util.stream.Collectors;

public interface HasStatsDefinition {

    StatRangeSet getStats();

    default List<String> getDisplayStats() {
        StatRangeSet stats = getStats();
        return stats.getStats().stream()
                .map(StatRange::getWithName)
                .collect(Collectors.toList());
    }

}
