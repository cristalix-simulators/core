package dev.matswuuu.simulator.visual.tutorial;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Collections;
import java.util.Set;

@Data
public class TutorialButtonConfig {

    private Set<@Valid TutorialButtonDefinition> buttons = Collections.emptySet();

}
