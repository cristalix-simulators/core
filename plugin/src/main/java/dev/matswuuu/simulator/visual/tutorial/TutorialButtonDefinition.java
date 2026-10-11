package dev.matswuuu.simulator.visual.tutorial;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TutorialButtonDefinition {

    private String key;
    @NotBlank
    private String location;
    @NotBlank
    private String tutorialId;

}
