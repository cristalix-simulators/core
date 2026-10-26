package dev.matswuuu.simulator.guide.config;

import dev.matswuuu.simulator.requirement.config.Requirement;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class GuideRequirement {

    @NotNull
    private Requirement requirement;
    private GuideHint hint;
    @NotBlank
    private String explanation;

}
