package dev.matswuuu.simulator.guide.config;

import dev.matswuuu.simulator.requirement.config.Requirement;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class GuideHint {

    @NotBlank
    private String text;
    private Requirement requirement;

}
