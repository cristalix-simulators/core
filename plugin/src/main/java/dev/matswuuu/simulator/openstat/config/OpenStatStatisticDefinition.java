package dev.matswuuu.simulator.openstat.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class OpenStatStatisticDefinition {

    @NotBlank
    @Size(max = 32)
    private String key;
    @NotBlank
    private String statistic;

}
