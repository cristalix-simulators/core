package dev.matswuuu.simulator.element;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.text.TextDisplay;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.Collection;
import java.util.Objects;

public class ResourceLayout extends HorizontalLayout {

    public ResourceLayout() {
        setSpacing(10);
    }

    private <T extends GameObject & CountableItem> AbstractElement<?> getEntry(T item,
                                                                               Color textColor) {
        Display display = getDisplay(item);
        CompoundDisplay displayElement = new CompoundDisplay()
                .setSize(display instanceof TextDisplay ? new V3(16, 16) : new V3(32, 32))
                .apply(display);
        Text text = new Text(formatQuantity(item));
        if (textColor != null) {
            text.setColor(textColor);
        }

        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(8)
                .setOriginAndAlign(Relative.CENTER)
                .addChild(displayElement, text);
        Tooltip.add(layout, () -> Tooltip.update(item));
        return layout;
    }

    private static Display getDisplay(GameObject item) {
        if (item instanceof GameResource) {
            TextDisplay textDisplay = ((GameResource) item).getTextDisplay();
            if (textDisplay != null && textDisplay.isValid()) {
                return textDisplay;
            }
        }
        return item.getDisplay();
    }

    private static <T extends GameObject & CountableItem> String formatQuantity(T item) {
        return formatQuantity(item, item.getQuantity());
    }

    /**
     * Formats a quantity of the item: resources follow their own short-format setting, other items
     * use the short form.
     */
    public static String formatQuantity(GameObject item, BigNumber quantity) {
        if (quantity == null) return "";
        if (item instanceof GameResource) {
            return ((GameResource) item).formatValue(quantity);
        }
        return quantity.getFormatted();
    }

    public <T extends GameObject & CountableItem> void setResources(Collection<? extends T> items) {
        clearChildren();
        for (T item : items) {
            addChild(getEntry(item, null));
        }
    }

    public <R extends GameObject & CountableItem, O extends GameObject & CountableItem> void setResources(
            Collection<? extends R> requiredItems,
            Collection<? extends O> ownedItems) {
        clearChildren();
        for (R requiredItem : requiredItems) {
            addChild(getEntry(requiredItem, hasEnough(requiredItem, ownedItems) ? null : AbstractMenu.DANGER_HOVER));
        }
    }

    private static <R extends GameObject & CountableItem, O extends GameObject & CountableItem> boolean hasEnough(
            R requiredItem,
            Collection<? extends O> ownedItems) {
        BigNumber requiredQuantity = requiredItem.getQuantity();
        if (requiredQuantity == null) return true;

        for (O ownedItem : ownedItems) {
            if (!Objects.equals(ownedItem.getStackKey(), requiredItem.getStackKey())) continue;

            BigNumber quantity = ownedItem.getQuantity();
            return quantity != null && quantity.greaterThanOrEqual(requiredQuantity);
        }
        return false;
    }

}
