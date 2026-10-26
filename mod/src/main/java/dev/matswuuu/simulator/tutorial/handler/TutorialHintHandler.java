package dev.matswuuu.simulator.tutorial.handler;

import dev.matswuuu.simulator.tutorial.hint.HintData;

public interface TutorialHintHandler<T extends HintData> {

    void showHint(T hintData);

    void removeHint(T hintData);

}
