package dev.matswuuu.simulator.element.graph;

/**
 * How a link looks.
 *
 * <p>A link carries no state of its own: its look is derived from the states of the two
 * nodes it joins, so this is a second, coarser axis than {@link GraphNodeState}.
 */
public enum GraphLinkState {
    /** Neither end is taken. */
    LOCKED,
    /** One end is taken, the other can be taken, dots run along such a link. */
    AVAILABLE,
    /** Both ends are taken. */
    UNLOCKED,
    /** One of the ends is closed forever by an exclusion. */
    EXCLUDED
}
