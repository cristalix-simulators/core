package dev.matswuuu.simulator.requirement.config;

import jakarta.validation.constraints.Min;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Log in to the server a number of times.
 *
 * <p>Every join counts as one. A battle pass quest is also credited once when its category resets
 * while the player is online, so an hourly "log in" quest can be completed without reconnecting.
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class LogInRequirement extends Requirement {

    @Min(1)
    private int times = 1;

}
