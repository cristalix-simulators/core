package dev.matswuuu.simulator.element.graph;

/**
 * How the background image is laid onto the screen.
 */
public enum GraphBackgroundMode {

    /** Native size in the center, no scaling. */
    NONE,

    /** Tiled: fits a 16x16 texture, the seams are never visible. */
    TILE,

    /** Cover: scaled by the larger side, the edges go off screen. */
    FILL,

    /** Exactly the screen width, centered by height. */
    FILL_WIDTH,

    /** Exactly the screen height, centered by width. */
    FILL_HEIGHT

}
