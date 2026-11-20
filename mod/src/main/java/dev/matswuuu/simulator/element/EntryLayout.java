package dev.matswuuu.simulator.element;

import dev.matswuuu.simulator.element.block.BlockElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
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

/**
 * A titled block of name/value rows with alternating backgrounds. Rows hold raw text, so any
 * formatting (colors, i18n keys) is up to the caller. {@link #clearEntries()} hides the block until
 * the next row is added.
 */
public class EntryLayout extends BlockElement<Mask> {

    @Getter
    private final GridLayout layout;

    public EntryLayout() {
        super(new Mask());
        this.layout = new GridLayout(LayoutPriority.VERTICAL);

        Mask mask = getContent()
                .setOutlineColor(AbstractMenu.outlineColor(AbstractMenu.BACKGROUND_COLOR))
                .addChild(layout);
        layout.registerEvent(LayoutRescaleEvent.class, event -> mask.setSize(layout.getSize()));
    }

    public EntryLayout setTitle(String title) {
        titleElement.setTitle(title);
        return this;
    }

    public EntryLayout addEntry(String displayName, String displayValue) {
        layout.addChild(getEntry(displayName, displayValue));
        setEnabled(true);
        return this;
    }

    public EntryLayout clearEntries() {
        layout.clearChildren();
        setEnabled(false);
        return this;
    }

    protected AbstractElement<?> getEntry(String displayName, String displayValue) {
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

}
