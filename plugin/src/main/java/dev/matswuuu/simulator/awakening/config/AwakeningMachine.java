package dev.matswuuu.simulator.awakening.config;

import dev.matswuuu.simulator.rare.Rarity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

@Data
public class AwakeningMachine {

    @NotBlank
    private String id;
    @NotEmpty
    private Set<@NotBlank String> objectTypes;
    @NotEmpty
    private Map<Rarity, @Positive Double> probabilities;
    @NotEmpty
    private Map<Rarity, @Positive Double> upgradePercents;
    @PositiveOrZero
    private double successProbabilityReductionPerLevel;
    @PositiveOrZero
    private double minProbability;
    @NotEmpty
    private Map<@NotBlank String, @Positive Integer> paymentResources;
    private String donateId;

    public double getProbability(Rarity rarity) {
        Double probability = probabilities.get(rarity);
        if (probability == null) {
            throw new IllegalStateException("Probability for AwakeningMachine '%s' and Rarity '%s' not found".formatted(id, rarity));
        }
        return probability;
    }

    public double getUpgradePercent(Rarity rarity) {
        Double percent = upgradePercents.get(rarity);
        if (percent == null) {
            throw new IllegalStateException("Upgrade percent for AwakeningMachine '%s' and Rarity '%s' not found".formatted(id, rarity));
        }
        return percent;
    }

}
