package dev.matswuuu.simulator.rare;

public interface HasRarityDefinition {

    Rarity getRarity();

    default boolean supports(HasRarity object) {
        return object.getRarity() == getRarity();
    }

}
