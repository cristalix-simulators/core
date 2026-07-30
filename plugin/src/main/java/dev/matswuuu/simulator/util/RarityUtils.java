package dev.matswuuu.simulator.util;

import dev.matswuuu.simulator.rare.Rarity;
import gg.cristalix.wada.color.Color;
import gg.cristalix.wada.color.palette.Palette;
import lombok.experimental.UtilityClass;

@UtilityClass
public class RarityUtils {

    public Color getColor(Rarity rarity) {
        return switch (rarity) {
            case COMMON -> Palette.GRAY_DARK_62;
            case RARE -> Palette.BLUE;
            case EPIC -> Palette.PURPLE_LIGHT;
            case LEGENDARY -> Palette.YELLOW_LIGHT;
            case MYTHIC -> Palette.RED_LIGHT;
            case SECRET -> new Color("#8cb8ff");
        };
    }

}
