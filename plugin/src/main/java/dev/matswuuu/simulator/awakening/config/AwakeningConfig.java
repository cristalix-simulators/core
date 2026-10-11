package dev.matswuuu.simulator.awakening.config;

import dev.matswuuu.config.wada.sound.SoundProperties;
import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.visual.worlddisplay.WorldDisplayDefinition;
import gg.cristalix.wada.color.Color;
import gg.cristalix.wada.color.palette.Palette;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Data
public class AwakeningConfig implements GameObjectConfig {

    @NotBlank
    private String targetObjectPoint = "awak-target";
    @NotBlank
    private String beamSourcePoint = "awak-beam";
    @NotNull
    private Color defaultBeamColor = Palette.RED;
    @NotNull
    private Map<String, @Valid WorldDisplayDefinition> lazerDisplays;

    @DurationMin(millis = 1)
    @NotNull
    private Duration firstPhaseDuration;
    @DurationMin(millis = 1)
    @NotNull
    private Duration secondPhaseDuration;
    @DurationMin(millis = 1)
    @NotNull
    private Duration successPhaseDuration;
    @DurationMin(millis = 1)
    @NotNull
    private Duration failedPhaseDuration;

    @NotBlank
    private String successAnimation;
    @NotBlank
    private String failedAnimation;

    private SoundProperties onStartSound;
    private SoundProperties onSuccessSound;
    private SoundProperties onFailedSound;

    @NotEmpty
    private Set<@Valid AwakeningMachine> machines;
    @Positive
    private double statUpgradePercent;
    @Valid
    @NotNull
    private AwakeningProtectionCatalystDefinition protectionCatalyst;

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        return List.of(protectionCatalyst);
    }

}
