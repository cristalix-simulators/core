package dev.matswuuu.simulator.schedule;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Set;

@Data
public class EventConfig {

    @NotEmpty
    private Set<EventProperties> events;

}
