package dev.matswuuu.simulator.visual.tutorial;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TutorialButtonDefinition {

    @NotBlank
    private String location;
    private String key;

}
