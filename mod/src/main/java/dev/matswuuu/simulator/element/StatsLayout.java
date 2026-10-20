package dev.matswuuu.simulator.element;

import dev.matswuuu.simulator.element.block.BlockElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.random.IntRange;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.stat.range.StatRange;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.LayoutPriority;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.mask.Mask;
import gg.cristalix.enginex.event.element.LayoutRescaleEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

import java.util.Collection;
import java.util.Comparator;

public class StatsLayout extends BlockElement<Mask> {

    @Getter
    private final GridLayout layout;
    private boolean autoUpdateTitle = true;

    public StatsLayout() {
        super(new Mask());
        this.layout = new GridLayout(LayoutPriority.VERTICAL);

        Mask mask = getContent()
                .setOutlineColor(AbstractMenu.outlineColor(AbstractMenu.BACKGROUND_COLOR))
                .addChild(layout);
        layout.registerEvent(LayoutRescaleEvent.class, event -> mask.setSize(layout.getSize()));
    }

    private Rectangle getEntry(String displayName, String displayValue) {
        int index = layout.getChildCount();

        Text keyText = new Text(displayName)
                .setPos(new V3(8, 0))
                .setOriginAndAlign(Relative.LEFT);
        Text valueText = new Text(displayValue)
                .setPos(new V3(-8, 0))
                .setOriginAndAlign(Relative.RIGHT);
        return new Rectangle()
                .setSize(new V3(titleElement.getMaxWidth(), 32))
                .setColor(index % 2 == 0 ? AbstractMenu.ROW_BACKGROUND : AbstractMenu.ROW_BACKGROUND_ALTERNATE)
                .addChild(keyText, valueText);
    }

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

        layout.clearChildren();
        stats.stream()
                .sorted(Comparator.comparing(Stat::getName))
                .map(this::getEntry)
                .forEach(layout::addChild);
        return this;
    }

    public StatsLayout setStats(StatRangeSet stats) {
        setEnabled(!stats.getStats().isEmpty());

        if (autoUpdateTitle) {
            IntRange statsCount = stats.getCount();
            titleElement.setTitle(SimulatorI18n.of(SimulatorI18n.STATS_COUNT_RANGE, statsCount.getMin(), statsCount.getMax()));
        }

        layout.clearChildren();
        stats.getStats().stream()
                .sorted(Comparator.comparing(StatRange::getName))
                .map(this::getEntry)
                .forEach(layout::addChild);
        return this;
    }

}
