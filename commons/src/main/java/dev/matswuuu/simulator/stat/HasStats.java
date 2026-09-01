package dev.matswuuu.simulator.stat;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public interface HasStats {

    Collection<Stat> getStats();

    default List<String> getDisplayStats() {
        return getStats().stream()
                .sorted(Comparator.comparing(Stat::getName))
                .map(Stat::getWithName)
                .collect(Collectors.toList());
    }

}
