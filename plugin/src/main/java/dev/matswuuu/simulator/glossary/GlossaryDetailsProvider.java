package dev.matswuuu.simulator.glossary;

import java.util.Map;

public interface GlossaryDetailsProvider {

    Map<String, GlossaryObjectDetails> getDetails();

}