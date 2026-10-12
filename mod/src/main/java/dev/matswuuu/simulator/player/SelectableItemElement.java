package dev.matswuuu.simulator.player;

import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.HasRarity;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.event.HoverEvent;
import gg.cristalix.enginex.event.element.ButtonActionEvent;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.ButtonReleaseActionEvent;
import gg.cristalix.enginex.event.element.ButtonRightActionEvent;
import gg.cristalix.enginex.event.input.MouseClickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.sound.SoundPlayer;
import lombok.Getter;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

public class SelectableItemElement<T extends GameObject> extends Button {

    private final static ButtonColor BUTTON_COLOR = HasRarityElement.COLOR
            .withNonActiveColor(Palette.GREEN_62)
            .withNonActiveOutlineColor(Palette.getOutlineColor(Palette.GREEN_62));

    private final CompoundDisplay display;
    private final SelectablePage<T> page;
    private final Text lockText;
    private final Text quantityText;
    @Getter
    private T item;

    @Getter
    private boolean selected;
    @Getter
    private boolean locked;
    @Getter
    private boolean markedForDeletion;

    public SelectableItemElement(SelectablePage<T> page, T item) {
        this.page = page;

        this.display = new CompoundDisplay()
                .setSize(new V3(52, 52))
                .setOriginAndAlign(Relative.CENTER);
        this.lockText = new Text("\uE347")
                .setPos(new V3(-8, -8))
                .setOriginAndAlign(Relative.BOTTOM_RIGHT)
                .setEnabled(false);
        this.quantityText = new Text()
                .setPos(new V3(-8, -8))
                .setOriginAndAlign(Relative.BOTTOM_RIGHT)
                .setEnabled(false);

        setOutlineGradientHeight(0.6);
        setButtonColor(BUTTON_COLOR);
        setSize(new V3(68, 68));
        addChild(display, lockText, quantityText);

        setItem(item);
        Tooltip.add(this, () -> Tooltip.update(item));
    }

    @Override
    protected void setupListeners() {
        registerEvent(HoverEvent.class, event -> {
            if (!active) return;
            Animation.stop(genericThis, "interactive");
            updateColor();

            if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) && Mouse.isButtonDown(1) && event.isHover()) {
                if (page.isDeletionEnabled() && page.isDeletable(item)) {
                    setMarkedForDeletion(!isMarkedForDeletion());
                    page.updateDeleteButton();
                }
            }
        });
        registerEvent(MouseClickEvent.class, event -> {
            if ((playSound && active) || (playSoundForInactive && !active)) {
                SoundPlayer.play(clickSound, 0.6f);
            }

            int mouse = event.getMouse();
            switch (mouse) {
                case 0:
                    if (page.isLockEnabled() && Keyboard.isKeyDown(Keyboard.KEY_LCONTROL)) {
                        setLocked(!isLocked());
                        page.sendUpdate(this);
                        return;
                    }
                    if (page.isSelectionEnabled()) {
                        page.setSelected(this, !isSelected());
                        return;
                    }
                    if (active) {
                        fireEvent(new ButtonLeftActionEvent(this));
                    }
                    break;
                case 1:
                    if (page.isDeletionEnabled() && page.isDeletable(item)) {
                        setMarkedForDeletion(!isMarkedForDeletion());
                        page.updateDeleteButton();
                        return;
                    }
                    if (active) {
                        fireEvent(new ButtonRightActionEvent(this));
                    }
                    break;
                case 2:
                    if (active) {
                        fireEvent(new ButtonReleaseActionEvent(this));
                    }
                    break;
            }

            smoothChangeColor(buttonColor.getActiveColor(), 0.06);
            Animation.play(genericThis, "interactive", 0.06, (e, progress) -> {
            }).onComplete(element -> updateColor());

            if (active) {
                fireEvent(new ButtonActionEvent(this, mouse));
            }
        });
    }

    public void setItem(T item) {
        this.item = item;
        display.apply(item);

        if (item instanceof HasRarity) {
            HasRarity hasRarity = (HasRarity) item;
            setOutlineGradientColor(HasRarityElement.fromRarity(hasRarity.getRarity()));
        }

        if (item instanceof CountableItem) {
            CountableItem countableItem = (CountableItem) item;
            BigNumber quantity = countableItem.getQuantity();
            if (quantity == null) {
                quantityText.setEnabled(false);
            } else {
                quantityText.setValue(quantity.getFormatted());
                quantityText.setEnabled(true);
            }
        }
    }

    @Override
    public Button setActiveInstant(boolean isActive) {
        Animation.stop(genericThis, "change_color");
        return super.setActiveInstant(isActive);
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
        setActiveInstant(!selected);
    }

    public void setLocked(boolean locked) {
        if (!page.isLockEnabled()) return;
        this.locked = locked;
        lockText.setEnabled(locked);
    }

    public void setMarkedForDeletion(boolean markedForDeletion) {
        if (!page.isDeletionEnabled() || locked) return;
        this.markedForDeletion = markedForDeletion;
        Animation.stop(genericThis, "change_color");
        if (markedForDeletion) {
            setButtonColorInstant(AbstractMenu.REMOVE_BUTTON);
        } else {
            setButtonColorInstant(BUTTON_COLOR);
        }
    }

}
