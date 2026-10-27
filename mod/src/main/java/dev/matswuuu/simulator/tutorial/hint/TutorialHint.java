package dev.matswuuu.simulator.tutorial.hint;

public interface TutorialHint {

    String getKey();

    boolean isConditionMet();

    boolean isActive();

    void setActive(boolean active);

    boolean isTargetHovered();

    default void start() {

    }

    default void remove() {

    }

}
