package dev.matswuuu.simulator.rare;

import java.util.Collections;
import java.util.List;

public interface HasRarityDefinition {

    Rarity getRarity();

    default List<String> getExtraDescription() {
        Rarity rarity = getRarity();
        return rarity == null
                ? Collections.emptyList()
                : Collections.singletonList("Редкость " + rarity.getColoredDisplayName());
    }

}
