package dev.matswuuu.simulator.player.config;

import jakarta.validation.constraints.Min;
import lombok.Data;

import java.util.Collections;
import java.util.Map;

@Data
public class PlayerConfig {

    private Map<String, Integer> inventoryBaseLimits = Collections.emptyMap();
    @Min(1)
    private int defaultItemLimit;

}
