package dev.matswuuu.simulator.stat.config;

import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.visual.display.text.TextDisplay;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public abstract class StatDefinition {

    @NotBlank
    private String name;
    @NotBlank
    private String displayName;
    @NotBlank
    private String description;
    @NotNull
    private TextDisplay textDisplay;
    private double defaultValue;
    private double softCap;
    private double minValue = Double.MIN_VALUE;
    private double maxValue = Double.MAX_VALUE;

    public abstract Stat createStat();

}
