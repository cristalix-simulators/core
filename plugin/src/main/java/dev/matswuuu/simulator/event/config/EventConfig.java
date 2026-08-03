package dev.matswuuu.simulator.event.config;

import dev.matswuuu.simulator.event.EventProperties;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Set;

@Data
public class EventConfig {

    @NotEmpty
    private Set<@NotNull EventProperties> events;

}
