package dev.matswuuu.simulator.tutorial;

import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.button.AbstractButton;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.screen.AbstractGuiScreen;
import gg.cristalix.enginex.element.screen.type.GuiScreenResize;

public interface TutorialMenu extends TutorialObject {

    @Override
    default void onMouseClick() {
        if (Enginex.getCurrentModal() != null) return;
        TutorialObject.super.onMouseClick();
    }

    default boolean tryOpenTutorial(TutorialSequence tutorialSequence) {
        if (tutorialSequence == null) return false;

        AbstractGuiScreen screen = (AbstractGuiScreen) this;
        if (screen instanceof GuiScreenResize) {
            GuiScreenResize<?> resize = (GuiScreenResize<?>) screen;
            AbstractButton<?> button = resize.getElementById("tutorial-button", AbstractButton.class);
            if (button != null) {
                resize.updateResize(button, false);
            }
        }

        String tutorialId = tutorialSequence.getId();
        if (tutorialId != null && !tutorialId.isEmpty()) {
            return TutorialService.get().open(tutorialId, false);
        } else {
            return false;
        }
    }

    default void addTutorialButton(TutorialSequence tutorialSequence) {
        if (tutorialSequence == null) return;

        AbstractGuiScreen screen = (AbstractGuiScreen) this;
        screen.addModal(TutorialService.get().tutorialModal(screen));

        Button button = TutorialService.get().infoButton(tutorialSequence);
        screen.addChild(button);

        if (screen instanceof GuiScreenResize) {
            GuiScreenResize<?> resize = (GuiScreenResize<?>) screen;
            resize.updateResize(button, false);
        }
    }

}
