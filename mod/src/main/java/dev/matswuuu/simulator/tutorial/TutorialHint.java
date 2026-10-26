package dev.matswuuu.simulator.tutorial;

public interface TutorialHint {

    boolean isRequired();

    boolean isActive();

    TutorialHint setActive(boolean active);

    void setSequence(TutorialSequence tutorialSequence);

    boolean isTargetHovered();

    default void start() {

    }

    default void remove() {

    }

}
