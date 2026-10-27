package dev.matswuuu.simulator.tutorial.handler;

import dev.matswuuu.simulator.tutorial.TutorialObject;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.tutorial.hint.ElementHintData;
import java.util.function.Supplier;

public class UITutorialHintHandler implements TutorialHintHandler<ElementHintData> {

    private final Supplier<? extends TutorialObject> menuSupplier;

    public UITutorialHintHandler(Supplier<? extends TutorialObject> uiSupplier) {
        this.menuSupplier = uiSupplier;
    }

    @Override
    public void showHint(ElementHintData hintData) {
        TutorialObject ui = menuSupplier.get();
        TutorialSequence tutorialSequence = ui.getTutorialSequence(hintData.getSequenceId())
                .orElseThrow(() -> new IllegalStateException("No tutorial sequence found for: " + hintData.getSequenceId()));

        if (hintData.getShowHintKey() != null) {
            tutorialSequence.show(hintData.getShowHintKey());
        } else if (hintData.getStartHintKey() != null) {
            tutorialSequence.start(hintData.getStartHintKey());
        } else {
            tutorialSequence.restart();
        }
    }

    @Override
    public void removeHint(ElementHintData hintData) {
        TutorialObject ui = menuSupplier.get();
        TutorialSequence tutorialSequence = ui.getTutorialSequence(hintData.getSequenceId())
                .orElseThrow(() -> new IllegalStateException("No tutorial sequence found for: " + hintData.getSequenceId()));
        tutorialSequence.hideAll();
    }

}
