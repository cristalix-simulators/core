package dev.matswuuu.simulator.tutorial.hint;

import gg.cristalix.enginex.math.V3;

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

    /**
     * The target's absolute top-left corner. {@code getAbsolutePos2d()} is the point the element's
     * origin lands on, not its corner, so a centred target needs half its scaled size backed out.
     */
    static V3 targetTopLeft(V3 originPoint, V3 size, V3 origin, V3 absoluteScale) {
        return originPoint.subtract(size.multiply(origin).multiply(absoluteScale));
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