package dev.matswuuu.simulator.player.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Duration;
import java.util.Collections;
import java.util.Map;

@Data
public class VipConfig {

    private Map<@NotBlank String, @NotNull Duration> periods = Collections.emptyMap();

}
