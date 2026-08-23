package dev.matswuuu.simulator.event.player.config;

import lombok.Data;

import java.time.Duration;

@Data
public class PlayerConfig {

    private Duration rebornDelay = Duration.ofSeconds(10);

}
