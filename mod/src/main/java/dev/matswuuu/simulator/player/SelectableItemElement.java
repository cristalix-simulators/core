package dev.matswuuu.simulator.player;

import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.rare.HasRarity;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

public class SelectableItemElement<T extends GameObject> extends Button {

    private static final ButtonColor DELETION_COLOR = ButtonColor.RED_62;

    private final CompoundDisplay display;
    private final Text lockText;

    private final SelectablePage<T> page;

    @Getter
    private T item;
    @Getter
    private boolean selected;
    @Getter
    private boolean markedForDeletion;
    @Getter
    private boolean locked;

    public SelectableItemElement(SelectablePage<T> page, T item) {
        this.page = page;

        this.display = new CompoundDisplay()
                .setSize(new V3(52, 52))
                .setOriginAndAlign(Relative.CENTER);
        this.lockText = new Text("\uE347")
                .setPos(new V3(-8, -8))
                .setOriginAndAlign(Relative.BOTTOM_RIGHT)
                .setEnabled(false);

        setButtonColor(ButtonColor.GRAY_62);
        setSize(new V3(68, 68));
        setOutlineGradientHeight(0.6);
        addChild(display, lockText);
        Tooltip.add(this, () -> Tooltip.update(this.item));

        setItem(item);
    }

    public SelectableItemElement<T> setItem(T item) {
        this.item = item;
        display.apply(item);

        if (item instanceof HasRarity) {
            HasRarity hasRarity = (HasRarity) item;
            setOutlineGradientColor(HasRarityElement.fromRarity(hasRarity.getRarity()));
        }

        return this;
    }

    public void setSelected(boolean selected) {
        if (!page.isSelectionEnabled()) return;
        this.selected = selected;
        setActiveInstant(!selected);
    }

    public void setMarkedForDeletion(boolean markedForDeletion) {
        if (!page.isDeletionEnabled() || locked) return;
        this.markedForDeletion = markedForDeletion;
        setButtonColor(markedForDeletion ? DELETION_COLOR : ButtonColor.GRAY_62);
    }

    public void setLocked(boolean locked) {
        if (!page.isLockEnabled()) return;
        this.locked = locked;
        lockText.setEnabled(locked);
    }

}
