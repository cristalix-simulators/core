package dev.matswuuu.simulator.visual.tutorial;

import lombok.Data;

import java.util.Collections;
import java.util.Set;

@Data
public class TutorialButtonConfig {

    private Set<TutorialButtonDefinition> buttons = Collections.emptySet();

}
