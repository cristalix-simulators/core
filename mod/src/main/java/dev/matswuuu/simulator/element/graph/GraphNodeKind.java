package dev.matswuuu.simulator.element.graph;

/**
 * Graph node weight, extracted from {@code wada-mod.jar} node data.
 */
public enum GraphNodeKind {
    /** Entry point, granted for free and always taken. */
    START,
    /** Regular small-bonus node. */
    NORMAL,
    /** Notable node worth routing for. */
    NOTABLE,
    /** Game-changing keystone node. */
    KEYSTONE,
    /** Picture only: not clickable, excluded from rules. */
    DECORATION;

    public boolean isPurchasable() {
        return this != DECORATION && this != START;
    }
}
