package dev.matswuuu.simulator.lootbox.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LootBoxRewardDefinition {

    @NotBlank
    private String gameObjectId;
    @Min(0)
    private double probability;

}
