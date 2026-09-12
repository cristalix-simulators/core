package dev.matswuuu.simulator.element.graph;

/**
 * How the graph scene texture is fitted to the screen.
 * Extracted from {@code wada-mod.jar} node style
 * ({@code GraphBackgroundMode}: NONE/TILE/FILL/FILL_WIDTH/FILL_HEIGHT).
 */
public enum GraphBackgroundMode {
    /** Native size, centered, no scaling. */
    NONE,
    /** Tiled repetition. */
    TILE,
    /** Cover: scaled by the larger side, edges bleed off-screen. */
    FILL,
    /** Exact screen width, vertically centered. */
    FILL_WIDTH,
    /** Exact screen height, horizontally centered. */
    FILL_HEIGHT
}
