package dev.matswuuu.simulator.stat.config;

import dev.matswuuu.simulator.stat.Stat;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.StringTokenizer;

@Data
public abstract class StatDefinition {

    @NotBlank
    private String name;
    @NotBlank
    private String displayName;
    @NotBlank
    private String description;

    public abstract Stat createStat();

}
