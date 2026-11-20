package dev.matswuuu.simulator.schedule;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;
import java.time.LocalTime;
import java.util.Set;

@Data
public class EventProperties {

    @NotBlank
    private String id;
    @NotBlank
    private String displayName;
    @NotEmpty
    @NotNull
    private Set<@NotNull LocalTime> times;
    @Positive
    private int minPlayers;
    @Positive
    private int maxPlayers;
    @DurationMin(minutes = 1)
    @NotNull
    private Duration duration;

}
