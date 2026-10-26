package dev.matswuuu.simulator.guide.config;

import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.tutorial.hint.Hint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class GuideRequirement {

    @NotNull
    private Requirement requirement;
    /**
     * Shown to the player while the stage is active and {@link #requirement} is not completed.
     */
    private Hint hint;
    @NotBlank
    private String explanation;

}
