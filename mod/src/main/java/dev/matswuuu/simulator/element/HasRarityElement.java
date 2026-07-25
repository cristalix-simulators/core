package dev.matswuuu.simulator.element;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.rare.Rarity;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Comparator;

@EqualsAndHashCode(callSuper = false)
@Data
public class HasRarityElement extends Button {

    public static final Comparator<GameObject> RARITY_ASC_COMPARATOR =
            Comparator.comparingInt(HasRarityElement::getRarityOrdinal);
    public static final Comparator<GameObject> RARITY_DESC_COMPARATOR =
            Comparator.comparingInt(HasRarityElement::getRarityOrdinal).reversed();

    private final CompoundDisplay display;
    private HasRarity hasRarity;

    public HasRarityElement() {
        this.display = new CompoundDisplay()
                .setSize(new V3(52, 52))
                .setOriginAndAlign(Relative.CENTER);

        setOutlineGradientHeight(0.6);
        setButtonColor(ButtonColor.GRAY_62);
        setSize(new V3(68, 68));
        addChild(display);

        Tooltip.add(this, () -> {
            if (hasRarity != null) {
                Tooltip.update((GameObject) hasRarity);
            }
        });
    }

    public static Color fromRarity(Rarity rarity) {
        switch (rarity) {
            case UNCOMMON:
                return Palette.GREEN_LIGHT;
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

    public static int getRarityOrdinal(GameObject item) {
        if (!(item instanceof HasRarity)) {
            return 0;
        }
        return ((HasRarity) item).getRarity().ordinal();
    }

    public HasRarityElement setItem(HasRarity hasRarity) {
        this.hasRarity = hasRarity;
        setOutlineGradientColor(fromRarity(hasRarity.getRarity()));
        if (hasRarity instanceof GameObject) {
            display.apply((GameObject) hasRarity);
        }
        return this;
    }

}
