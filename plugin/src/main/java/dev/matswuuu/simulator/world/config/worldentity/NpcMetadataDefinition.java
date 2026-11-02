package dev.matswuuu.simulator.world.config.worldentity;

import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.world.WorldEntityDisplaySettings;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class NpcMetadataDefinition extends WorldEntityMetadataDefinition {

    @NotBlank
    private String description;
    @Valid
    @NotNull
    private Display display;

    private WorldEntityDisplaySettings menuDisplay;
}
