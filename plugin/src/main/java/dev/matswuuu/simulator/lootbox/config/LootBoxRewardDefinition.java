package dev.matswuuu.simulator.lootbox.config;

import dev.matswuuu.config.wada.sound.SoundProperties;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.Rarity;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class LootBoxRewardDefinition {

    @NotBlank
    private String gameObjectId;
    @Min(0)
    private double probability;
    private SoundProperties onDropSound;
    /**
     * How many are given at once, for rewards that are counted: resources, boosters and the like.
     */
    @NotNull
    private BigNumber quantity = new BigNumber(1);
    /**
     * Rarity shown for a reward whose definition has none of its own.
     */
    @NotNull
    private Rarity rarity = Rarity.COMMON;

}
