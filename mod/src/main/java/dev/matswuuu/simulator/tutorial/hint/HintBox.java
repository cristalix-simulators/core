package dev.matswuuu.simulator.tutorial.hint;

import gg.cristalix.enginex.math.V3;

/**
 * Pure geometry for a hint that follows a target it does not own.
 *
 * <p>Absolute sizes are the units the engine compares against the scaled resolution: element size
 * times absolute scale. A hint that lives outside the target's parent must undo that parent's
 * position and scale before writing its own local box, which is what these three methods do.
 */
final class HintBox {

    private HintBox() {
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
