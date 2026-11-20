package dev.matswuuu.simulator.visual;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Collections;
import java.util.List;

@Data
public class VisualObjectConfig {

    private List<@Valid VisualObjectGroup> groups = Collections.emptyList();

}
