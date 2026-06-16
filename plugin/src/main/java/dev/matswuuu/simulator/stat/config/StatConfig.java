package dev.matswuuu.simulator.stat.config;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Set;

@Data
public class StatConfig {

    @NotEmpty
    private Set<StatDefinition> stats;

}
