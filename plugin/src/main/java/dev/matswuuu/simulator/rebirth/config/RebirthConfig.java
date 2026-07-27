package dev.matswuuu.simulator.rebirth.config;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Set;

@Data
public class RebirthConfig {

    @NotEmpty
    private Set<RebirthLevelProperties> levels;

}
