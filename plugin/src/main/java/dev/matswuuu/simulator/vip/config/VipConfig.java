package dev.matswuuu.simulator.vip.config;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.Duration;
import java.util.Collections;
import java.util.Map;

@Data
public class VipConfig {

    private Map<@NotBlank String, @NotNull Duration> periods = Collections.emptyMap();
    @Max(1)
    @Min(0)
    private double battlePassXpBonusMultiplier;

}
