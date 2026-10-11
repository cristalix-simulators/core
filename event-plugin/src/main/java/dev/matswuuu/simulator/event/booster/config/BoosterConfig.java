package dev.matswuuu.simulator.event.booster.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Duration;
import java.util.Collections;
import java.util.List;

@Data
public class BoosterConfig {

    @NotBlank
    private String spawnPoint = "booster";
    @NotNull
    private Duration spawnInterval;
    private int maxActiveBoosters = -1;
    private double pickupRadius = 1.5;
    @NotEmpty
    private List<@Valid BoosterDefinition> boosters = Collections.emptyList();

}
