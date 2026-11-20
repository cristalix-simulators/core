package dev.matswuuu.simulator.element;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.random.IntRange;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.stat.range.StatRange;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import gg.cristalix.enginex.element.AbstractElement;

import java.util.Collection;
import java.util.Comparator;

public class StatsLayout extends EntryLayout {

    private boolean autoUpdateTitle = true;

    protected AbstractElement<?> getEntry(Stat stat) {
        return getEntry(stat.getDisplayName(), stat.getColor() + stat.getDisplayValue());
    }

    protected AbstractElement<?> getEntry(StatRange<?> stat) {
        return getEntry(stat.getDisplayName(), stat.getDisplayValue());
    }

    public StatsLayout setStats(Collection<Stat> stats) {
        setEnabled(!stats.isEmpty());

        if (autoUpdateTitle) {
            titleElement.setTitle(SimulatorI18n.of(SimulatorI18n.STATS_TITLE));
        }

        getLayout().clearChildren();
        stats.stream()
                .sorted(Comparator.comparing(Stat::getName))
                .map(this::getEntry)
                .forEach(getLayout()::addChild);
        return this;
    }

    public StatsLayout setStats(StatRangeSet stats) {
        setEnabled(!stats.getStats().isEmpty());

        if (autoUpdateTitle) {
            IntRange statsCount = stats.getCount();
            titleElement.setTitle(SimulatorI18n.of(SimulatorI18n.STATS_COUNT_RANGE, statsCount.getMin(), statsCount.getMax()));
        }

        getLayout().clearChildren();
        stats.getStats().stream()
                .sorted(Comparator.comparing(StatRange::getName))
                .map(this::getEntry)
                .forEach(getLayout()::addChild);
        return this;
    }

}
