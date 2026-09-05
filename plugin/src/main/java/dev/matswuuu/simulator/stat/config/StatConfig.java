package dev.matswuuu.simulator.stat.config;

import dev.matswuuu.simulator.stat.Stat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Collections;
import java.util.Set;

@Data
public class StatConfig {

    @NotEmpty
    private Set<@Valid StatDefinition> stats;
    private Set<Stat> defaultStats = Collections.emptySet();

}
