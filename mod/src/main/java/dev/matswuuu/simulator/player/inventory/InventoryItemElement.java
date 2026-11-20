package dev.matswuuu.simulator.player.inventory;

import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.HasRarity;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

public class InventoryItemElement extends Button {

    public static final V3 SIZE = new V3(68, 68);

    @Getter
    private final GameObject item;
    @Getter
    private boolean selected;

    public InventoryItemElement(GameObject item) {
        this.item = item;

        CompoundDisplay display = new CompoundDisplay()
                .setSize(new V3(52, 52))
                .setOriginAndAlign(Relative.CENTER)
                .apply(item);
        Text quantityText = new Text()
                .setPos(new V3(-8, -8))
                .setOriginAndAlign(Relative.BOTTOM_RIGHT)
                .setEnabled(false);

        if (item instanceof HasRarity) {
            setOutlineGradientColor(HasRarityElement.fromRarity(((HasRarity) item).getRarity()));
        }
        if (item instanceof CountableItem) {
            BigNumber quantity = ((CountableItem) item).getQuantity();
            if (quantity != null) {
                quantityText.setValue(quantity.getFormatted());
                quantityText.setEnabled(true);
            }
        }

        setOutlineGradientHeight(0.6);
        setButtonColor(AbstractMenu.ITEM_BUTTON);
        setSize(SIZE);
        addChild(display, quantityText);
        Tooltip.add(this, () -> Tooltip.update(item));
    }

    @Override
    public Button setActiveInstant(boolean isActive) {
        Animation.stop(genericThis, "change_color");
        return super.setActiveInstant(isActive);
    }

    public InventoryItemElement setSelected(boolean selected) {
        this.selected = selected;
        setActiveInstant(!selected);
        return this;
    }

}
