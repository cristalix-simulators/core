package dev.matswuuu.simulator.event.world.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class EventWorldConfig {

    @NotBlank
    private String spawnPoint = "spawn";
    @NotEmpty
    private List<@Valid EventWorldDefinition> worlds;
//    private int randomWorldsCount = 1;
//    private Set<EventWorldDefinition> randomWorlds = Collections.emptySet();

}
