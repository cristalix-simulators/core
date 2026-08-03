package dev.matswuuu.simulator.awakening.config;

import dev.matswuuu.simulator.rare.Rarity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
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
    private Map<Rarity, Double> probabilities;
    @NotEmpty
    private Map<@NotBlank String, Integer> paymentResources;
    private String donateId;

    public double getProbability(Rarity rarity) {
        Double probability = probabilities.get(rarity);
        if (probability == null) {
            throw new IllegalStateException("Probability for AwakeningMachine '%s' and Rarity '%s' not found".formatted(id, rarity));
        }
        return probability;
    }

}
