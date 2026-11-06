package dev.matswuuu.simulator.tutorial.hint;

import gg.cristalix.enginex.math.V3;

public interface TutorialHint {

    String getKey();

    boolean isConditionMet();

    boolean isActive();

    void setActive(boolean active);

    boolean isTargetHovered();

    /** Whether the hint has something to point at; a sequence skips the hints that do not. */
    default boolean isAvailable() {
        return true;
    }

    default void start() {

    }

    default void remove() {

    }

    /** The hint's local position for an absolute top-left, inside a parent at {@code parentTopLeft}. */
    static V3 hintPos(V3 targetTopLeft, V3 parentTopLeft, V3 parentScale) {
        return targetTopLeft.subtract(parentTopLeft).divide(parentScale);
    }

    /** The hint's local size that renders at the target's absolute size. */
    static V3 hintSize(V3 targetSize, V3 targetScale, V3 parentScale) {
        return targetSize.multiply(targetScale).divide(parentScale);
    }

}