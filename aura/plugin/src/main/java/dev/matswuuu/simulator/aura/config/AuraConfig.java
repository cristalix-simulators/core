package dev.matswuuu.simulator.aura.config;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Collection;
import java.util.Set;

@Data
public class AuraConfig {

    @NotEmpty
    private Set<AuraDefinition> auras;

}
