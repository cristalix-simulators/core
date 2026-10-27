package dev.matswuuu.simulator.tutorial.handler;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.tutorial.hint.ElementHintData;
import gg.cristalix.enginex.Enginex;

import java.util.function.Supplier;

public class MenuTutorialHintHandler implements TutorialHintHandler<ElementHintData> {

    private final Supplier<AbstractMenu> menuSupplier;

    public MenuTutorialHintHandler(Supplier<AbstractMenu> menuSupplier) {
        this.menuSupplier = menuSupplier;
    }

    @Override
    public void showHint(ElementHintData hintData) {
        AbstractMenu menu = menuSupplier.get();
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
        AbstractMenu menu = menuSupplier.get();
        TutorialSequence tutorialSequence = menu.getTutorialSequence(hintData.getSequenceId())
                .orElseThrow(() -> new IllegalStateException("No tutorial sequence found for: " + hintData.getSequenceId()));
        tutorialSequence.hideAll();
    }

}
