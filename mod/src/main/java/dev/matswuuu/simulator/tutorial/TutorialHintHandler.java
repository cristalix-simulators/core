package dev.matswuuu.simulator.tutorial;

import com.google.gson.JsonObject;
import dev.matswuuu.simulator.tutorial.hint.HintData;

public interface TutorialHintHandler {

    void showHint(HintData hintData);

    void removeHint(HintData hintData);

}
