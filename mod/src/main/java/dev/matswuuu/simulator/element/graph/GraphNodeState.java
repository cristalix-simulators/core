package dev.matswuuu.simulator.element.graph;

/**
 * Per-viewer graph node state, extracted from {@code wada-mod.jar} node data.
 */
public enum GraphNodeState {
    /** Requirements not met. */
    LOCKED,
    /** Permanently closed: another node in the exclusivity group was taken. */
    EXCLUDED,
    /** Requirements met but not enough points. */
    AVAILABLE,
    /** Requirements met and affordable right now. */
    AFFORDABLE,
    /** Purchased below max rank. */
    PARTIAL,
    /** Fully purchased. */
    MAXED;

    public boolean isTaken() {
        return this == PARTIAL || this == MAXED;
    }
}
