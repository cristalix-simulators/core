package dev.matswuuu.simulator.lootbox;

import gg.cristalix.enginex.element.AbstractElement;

public interface LootBoxReward {

    String getId();

    double getProbability();

    AbstractElement<?> getDisplayElement();

    // TODO: Maybe add methods like formatSlotElement, formatPreviewElement

    default boolean isDropped() {
        return true;
    }

    default boolean isBanned() {
        return false;
    }

}
