package dev.matswuuu.simulator.stat.config;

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

}
