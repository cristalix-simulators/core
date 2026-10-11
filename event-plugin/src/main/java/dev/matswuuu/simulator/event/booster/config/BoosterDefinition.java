package dev.matswuuu.simulator.event.booster.config;

import dev.matswuuu.simulator.visual.display.model.EntityModelDisplay;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class BoosterDefinition {

    @NotBlank
    private String id;
    @NotNull
    private EntityModelDisplay modelDisplay;
    @Valid
    @NotNull
    private BoosterRewardDefinition reward;

}
