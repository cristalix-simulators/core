package dev.matswuuu.simulator.awakening.config;

import dev.matswuuu.simulator.visual.display.model.EntityModelDisplay;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.matswuuu.simulator.visual.worlddisplay.WorldDisplayDefinition;
import gg.cristalix.wada.color.Color;
import gg.cristalix.wada.color.palette.Palette;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;
import java.util.Set;

@Data
public class AwakeningConfig {

    @NotBlank
    private String targetObjectPoint = "awak-target";
    @NotBlank
    private String beamSourcePoint = "awak-beam";
    @NotNull
    private Color defaultBeamColor = Palette.RED;
    @NotNull
    private WorldDisplayDefinition lazerDisplay;
    @DurationMin(millis = 1)
    @NotNull
    private Duration firstPhaseDuration;
    @DurationMin(millis = 1)
    @NotNull
    private Duration secondPhaseDuration;
    @NotEmpty
    private Set<AwakeningMachine> machines;

}
