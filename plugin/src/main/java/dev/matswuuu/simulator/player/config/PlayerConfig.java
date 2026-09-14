package dev.matswuuu.simulator.player.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.Collections;
import java.util.Map;

@Data
public class PlayerConfig {

    private Map<@NotBlank String, @Positive Integer> inventoryBaseLimits = Collections.emptyMap();
    private Map<@NotBlank String, @Positive Integer> cargoModuleLimits = Collections.emptyMap();
    @Min(1)
    private int defaultItemLimit;

}
