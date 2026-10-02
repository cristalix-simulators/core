package dev.matswuuu.simulator.requirement.config.world;

import dev.matswuuu.simulator.requirement.config.Requirement;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Whether the world is open to the player right now, which is what
 * {@code SimulatorWorldService#isAvailable} answers: its own requirements met. Not to be confused
 * with {@link TeleportToWorldRequirement}, which asks whether the player has been there.
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class WorldRequirement extends Requirement {

    @NotBlank
    private String worldId;

}
