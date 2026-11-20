package dev.matswuuu.simulator.rare;

import dev.matswuuu.simulator.i18n.SimulatorI18n;

import java.util.Collections;
import java.util.List;

public interface HasRarity {

    Rarity getRarity();

    default String getDisplayNameColor() {
        return getRarity().getTextColor();
    }

    default List<String> getExtraDescription() {
        Rarity rarity = getRarity();
        return rarity == null
                ? Collections.emptyList()
                : Collections.singletonList(SimulatorI18n.of(
                        SimulatorI18n.COMMON_RARITY_LABEL,
                        rarity.getColoredDisplayName()));
    }

}
