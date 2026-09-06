package dev.matswuuu.simulator.element;

import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.rare.Rarity;
import dev.xdark.clientapi.item.Item;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.C7xColor;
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
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Comparator;

@EqualsAndHashCode(callSuper = false)
@Data
public class HasRarityElement extends Button {

    public static final ButtonColor COLOR = ButtonColor.GRAY_62
            .withNonActiveOutlineColor(Palette.BLUE);

    public static final Comparator<GameObject> RARITY_ASC_COMPARATOR =
            Comparator.comparingInt(HasRarityElement::getRarityOrdinal);
    public static final Comparator<GameObject> RARITY_DESC_COMPARATOR =
            Comparator.comparingInt(HasRarityElement::getRarityOrdinal).reversed();

    private final CompoundDisplay display;
    private final Text quantityText;

    private HasRarity hasRarity;
    private boolean leverMode;
    private boolean selected;

    public HasRarityElement() {
        this.display = new CompoundDisplay()
                .setSize(new V3(52, 52))
                .setOriginAndAlign(Relative.CENTER);
        this.quantityText = new Text()
                .setPos(new V3(-8, -8))
                .setOriginAndAlign(Relative.BOTTOM_RIGHT)
                .setEnabled(false);

        setOutlineGradientHeight(0.6);
        setButtonColor(COLOR);
        setSize(new V3(68, 68));
        addChild(display, quantityText);

        Tooltip.add(this, () -> {
            if (hasRarity != null) {
                Tooltip.update((GameObject) hasRarity);
            }
        });
    }

    public static Color fromRarity(Rarity rarity) {
        if (rarity == null) {
            return null;
        }
        switch (rarity) {
            case RARE:
                return Palette.BLUE;
            case EPIC:
                return Palette.PURPLE_LIGHT;
            case LEGENDARY:
                return Palette.YELLOW_LIGHT;
            case MYTHIC:
                return Palette.RED_LIGHT;
            case SECRET:
                return new Color("#8cb8ff");
            default:
                return null;
        }
    }

    public static ButtonColor buttonFromRarity(Rarity rarity) {
        Color defaultColor = fromRarity(rarity);
        if (defaultColor == null) {
            return HasRarityElement.COLOR;
        }

        switch (rarity) {
            case RARE:
                return ButtonColor.BLUE;
            case EPIC:
                return ButtonColor.PURPLE;
            case LEGENDARY:
                return ButtonColor.YELLOW;
            case MYTHIC:
                return ButtonColor.RED;
            case SECRET:
                return new ButtonColor(
                        new Color("#8cb8ff"),
                        new Color("#8cb8ff"),
                        new Color("#8cb8ff"),
                        new Color("#8cb8ff")
                );
            default:
                return ButtonColor.GRAY;
        }
    }

    public static int getRarityOrdinal(GameObject item) {
        if (!(item instanceof HasRarity)) {
            return 0;
        }
        return ((HasRarity) item).getRarity().ordinal();
    }

    @Override
    protected void setupListeners() {
        registerEvent(HoverEvent.class, event -> {
            if (!active) return;
            Animation.stop(genericThis, "interactive");
            updateColor();
        });

        registerEvent(MouseClickEvent.class, event -> {
            if ((playSound && active) || (playSoundForInactive && !active)) {
                SoundPlayer.play(clickSound, 0.6f);
            }
            if (leverMode || !active) return;

            smoothChangeColor(buttonColor.getActiveColor(), 0.06);
            Animation.play(genericThis, "interactive", 0.06, (e, progress) -> {
            }).onComplete(element -> updateColor());

            int mouse = event.getMouse();
            fireEvent(new ButtonActionEvent(this, mouse));

            switch (mouse) {
                case 0:
                    fireEvent(new ButtonLeftActionEvent(this));
                    break;
                case 1:
                    fireEvent(new ButtonRightActionEvent(this));
                    break;
                case 2:
                    fireEvent(new ButtonReleaseActionEvent(this));
                    break;
            }
        });
    }

    @Override
    public Button setActiveInstant(boolean isActive) {
        Animation.stop(this, "change_color");
        setOutlineColor(null);
        return super.setActiveInstant(isActive);
    }

    public HasRarityElement setItem(HasRarity hasRarity) {
        this.hasRarity = hasRarity;
        setOutlineGradientColor(fromRarity(hasRarity.getRarity()));
        if (hasRarity instanceof GameObject) {
            display.apply((GameObject) hasRarity);
        }
        if (hasRarity instanceof CountableItem) {
            CountableItem countableItem = (CountableItem) hasRarity;
            BigNumber quantity = countableItem.getQuantity();
            quantityText.setValue(quantity == null ? "" : quantity.getFormatted());
        } else {
            quantityText.setValue("");
        }
        return this;
    }

    public HasRarityElement setLeverMode(boolean leverMode) {
        this.leverMode = leverMode;
        return this;
    }

    public HasRarityElement setSelected(boolean selected) {
        this.selected = selected;
        setActiveInstant(!selected);
        return this;
    }

}
