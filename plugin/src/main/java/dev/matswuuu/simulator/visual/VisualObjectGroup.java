package dev.matswuuu.simulator.visual;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import jakarta.validation.constraints.NotEmpty;

import java.time.Duration;
import java.util.List;

@Data
public class VisualObjectGroup {

    @NotEmpty
    private List<@NotBlank String> objectKeys;
    @DurationMin(millis = 1)
    private Duration changeInterval;

}
