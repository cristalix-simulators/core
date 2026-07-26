package dev.matswuuu.simulator.rare;

import java.util.Collections;
import java.util.List;

public interface HasRarity {

    Rarity getRarity();

    default List<String> getExtraDescription() {
        return Collections.singletonList("Редкость " + getRarity().getColoredDisplayName());
    }

}
