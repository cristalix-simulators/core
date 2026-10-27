package dev.matswuuu.simulator.tutorial.handler;

import dev.matswuuu.simulator.tutorial.TutorialObject;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.tutorial.hint.ElementHintData;
import gg.cristalix.enginex.Enginex;

import java.util.function.Supplier;

public class MenuTutorialHintHandler implements TutorialHintHandler<ElementHintData> {

    private final Supplier<? extends TutorialObject> menuSupplier;

    public MenuTutorialHintHandler(Supplier<? extends TutorialObject> menuSupplier) {
        this.menuSupplier = menuSupplier;
    }

    @Override
    public void showHint(ElementHintData hintData) {
        TutorialObject menu = menuSupplier.get();
        TutorialSequence tutorialSequence = menu.getTutorialSequence(hintData.getSequenceId())
                .orElseThrow(() -> new IllegalStateException("No tutorial sequence found for: " + hintData.getSequenceId()));

        if (hintData.getHintKey() != null) {
            tutorialSequence.start(hintData.getHintKey());
        } else {
            tutorialSequence.restart();
        }
    }

    @Override
    public void removeHint(ElementHintData hintData) {
        TutorialObject menu = menuSupplier.get();
        TutorialSequence tutorialSequence = menu.getTutorialSequence(hintData.getSequenceId())
                .orElseThrow(() -> new IllegalStateException("No tutorial sequence found for: " + hintData.getSequenceId()));
        tutorialSequence.hideAll();
    }

}
