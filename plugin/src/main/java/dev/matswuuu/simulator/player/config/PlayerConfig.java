package dev.matswuuu.simulator.player.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

@Data
public class PlayerConfig {

    private double maxHealth = 20;
    private Map<@NotBlank String, @Positive Integer> inventoryBaseLimits = Collections.emptyMap();
    private Map<@NotBlank String, @Positive Integer> cargoModuleLimits = Collections.emptyMap();
    private Set<@NotBlank String> unlimitedItems = Collections.emptySet();
    private Set<@NotBlank String> unlimitedItemTypes = Collections.emptySet();
    @Min(1)
    private int defaultItemLimit;

}
