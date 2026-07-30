package dev.matswuuu.simulator.awakening.config;

import gg.cristalix.wada.color.Color;
import gg.cristalix.wada.color.palette.Palette;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Set;

@Data
public class AwakeningConfig {

    @NotBlank
    private String targetObjectPoint = "awak-target";
    @NotBlank
    private String beamSourcePoint = "awak-beam";
    @NotNull
    private Color defaultBeamColor = Palette.RED;

}
