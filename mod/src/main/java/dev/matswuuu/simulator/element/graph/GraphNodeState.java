package dev.matswuuu.simulator.element.graph;

/**
 * State of a graph node, counted on the server.
 *
 * <p>These values are the shared visual contract of a graph: a state picks a frame texture
 * through {@link GraphNodeFrames}, a link colour through {@link GraphLinkColors}, a plate
 * alpha, and — for {@code AFFORDABLE} only — the pulse. A consumer that has more states
 * than the quest menu, which only ever produces {@code MAXED}, {@code AVAILABLE} and
 * {@code LOCKED}, can produce partial progress, a mutually exclusive branch or a node
 * whose cost is affordable but out of reach through this enum without touching the
 * package.
 *
 * <p>The {@code AFFORDABLE} pulse advances at {@code PULSE_SPEED}, 0.045 rad/s, which is
 * deliberately slow: it is a hint that the node can be taken, not an alarm.
 */
public enum GraphNodeState {
    LOCKED,
    /** Closed forever: another node of the exclusive group is already taken. */
    EXCLUDED,
    /** Requirements met, but there are not enough points. */
    AVAILABLE,
    /** Requirements met and there are enough points, it can be taken right now. */
    AFFORDABLE,
    PARTIAL,
    MAXED;

    public boolean isTaken() {
        return this == PARTIAL || this == MAXED;
    }
}
