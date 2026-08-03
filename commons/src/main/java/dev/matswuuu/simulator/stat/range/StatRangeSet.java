package dev.matswuuu.simulator.stat.range;

import dev.matswuuu.simulator.random.IntRange;
import dev.matswuuu.simulator.stat.Stat;
import lombok.Data;

import java.util.*;
import java.util.stream.Collectors;

@Data
public class StatRangeSet {

    private IntRange count;
    private Set<StatRange<?>> stats;

    public Set<Stat> random() {
        int count = this.count.random();

        List<StatRange<?>> list = new ArrayList<>(stats);
        Collections.shuffle(list);
        return list.subList(0, count).stream()
                .map(StatRange::random)
                .collect(Collectors.toSet());
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public void normalize(Collection<Stat> stats) {
        statLoop: for (Stat stat : stats) {
            for (StatRange range : this.stats) {
                if (range.supports(stat)) {
                    stat.setDisplayName(range.getDisplayName());
                    stat.setTextureDisplay(range.getTextureDisplay());
                    range.normalize(stat);
                    continue statLoop;
                }
            }
        }
    }

}

