package dev.matswuuu.simulator.glossary;

import dev.matswuuu.simulator.game.GameObjectDefinition;

import java.util.Map;

public interface GlossaryDetailsProvider {

    Map<String, GlossaryObjectDetails> getDetails();

}