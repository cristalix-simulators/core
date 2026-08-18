package dev.matswuuu.simulator.event.config;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Set;

@Data
public class EventConfig {

    @NotEmpty
    private Set<@NotNull EventProperties> events;

}
