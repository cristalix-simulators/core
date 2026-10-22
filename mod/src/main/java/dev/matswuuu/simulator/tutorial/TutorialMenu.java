package dev.matswuuu.simulator.tutorial;

import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.button.AbstractButton;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.screen.AbstractGuiScreen;
import gg.cristalix.enginex.element.screen.type.GuiScreenResize;

public interface TutorialMenu extends TutorialHandler {

    @Override
    default void onMouseClick() {
        if (Enginex.getCurrentModal() != null) return;
        TutorialHandler.super.onMouseClick();
    }

    @Override
    default boolean isTutorialBlockingClick() {
        if (Enginex.getCurrentModal() != null) return false;
        return TutorialHandler.super.isTutorialBlockingClick();
    }

    @Override
    default boolean tryOpenTutorial() {
        AbstractGuiScreen screen = (AbstractGuiScreen) this;
        if (screen instanceof GuiScreenResize) {
            GuiScreenResize<?> resize = (GuiScreenResize<?>) screen;
            AbstractButton<?> button = resize.getElementById("tutorial-button", AbstractButton.class);
            if (button != null) {
                resize.updateResize(button, false);
            }
        }

        return TutorialHandler.super.tryOpenTutorial();
    }

    @Override
    default void init() {
        String tutorialId = getTutorialId();
        TutorialSequence tutorialSequence = getTutorialSequence();
        AbstractGuiScreen screen = (AbstractGuiScreen) this;
        screen.addModal(TutorialService.get().tutorialModal(screen));

        Button button = TutorialService.get().infoButton(tutorialId, tutorialSequence);
        screen.addChild(button);

        if (screen instanceof GuiScreenResize) {
            GuiScreenResize<?> resize = (GuiScreenResize<?>) screen;
            resize.updateResize(button, false);
        }
    }

}
