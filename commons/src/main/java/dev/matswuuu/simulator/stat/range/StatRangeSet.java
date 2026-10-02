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

    /**
     * The range a stat came from, or empty when none of them covers it. Exposed so a caller can say
     * which bounds a value was held to instead of dumping the whole set.
     */
    public Optional<StatRange<?>> findRange(Stat stat) {
        return stats.stream()
                .filter(range -> range.supports(stat))
                .findFirst();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public void normalize(Collection<Stat> stats) {
        for (Stat stat : stats) {
            Optional<StatRange<?>> found = findRange(stat);
            if (!found.isPresent()) {
                continue;
            }
            // Raw so that normalize(Stat) accepts this stat: the range matched by name, and each
            // subclass guards the type itself in supports().
            StatRange range = found.get();
            stat.setDisplayName(range.getDisplayName());
            stat.setTextureDisplay(range.getTextureDisplay());
            range.normalize(stat);
        }
    }

}

