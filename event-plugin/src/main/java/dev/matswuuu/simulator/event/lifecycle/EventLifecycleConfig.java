package dev.matswuuu.simulator.event.lifecycle;

import dev.matswuuu.config.wada.counting.CountingProperties;
import dev.matswuuu.simulator.event.world.config.EventWorldConfig;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;

@Data
public class EventLifecycleConfig {

    @NotNull
    private Duration preparingDuration = Duration.ofSeconds(5);
    @DurationMin(minutes = 1)
    private Duration gameDuration;
    @NotNull
    private Duration endDuration = Duration.ofSeconds(15);

    @NotNull
    private CountingProperties preparingCounting;

}
