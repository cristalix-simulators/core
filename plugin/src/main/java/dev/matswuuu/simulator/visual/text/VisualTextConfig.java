package dev.matswuuu.simulator.visual.text;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Set;

@Data
public class VisualTextConfig {

    @NotEmpty
    private Set<@Valid VisualTextDefinition> texts;

}
