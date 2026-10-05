package dev.matswuuu.simulator.element.graph;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * Fill and stroke colour of a link per {@link GraphLinkState}.
 *
 * <p>A {@code null} stroke means fill only: {@link GraphLinkRenderer} then skips the
 * stroke pass for that link and draws a single pass. {@link #getStroke(GraphLinkState)}
 * returns {@code null} for a state that has no stroke set.
 *
 * <p>A consumer assigns these one per line from its own config, which stores colours as
 * packed ARGB ints, so it converts them to {@link Color} on the way in. The setters are
 * fluent to keep such an assignment a single expression.
 *
 * <p>The defaults, and anything a consumer assigns without cloning, are {@link Palette}
 * constants handed out by reference. {@link #getFill(GraphLinkState)} and
 * {@link #getStroke(GraphLinkState)} therefore return the palette's own instance, not a
 * copy: a caller that mutates one corrupts the palette for every other graph.
 * {@link GraphLink#refresh(GraphStyle)} clones before the link holds on to it.
 */
@Setter
@Accessors(chain = true)
public class GraphLinkColors {

    private Color lockedFill = AbstractMenu.GRAPH_LOCKED;
    private Color lockedStroke;
    private Color availableFill = AbstractMenu.GRAPH_LINK_AVAILABLE;
    private Color availableStroke;
    private Color unlockedFill = AbstractMenu.GRAPH_LINK_UNLOCKED;
    private Color unlockedStroke;
    private Color excludedFill = AbstractMenu.GRAPH_LINK_EXCLUDED;
    private Color excludedStroke;

    public Color getFill(GraphLinkState state) {
        switch (state) {
            case UNLOCKED:
                return unlockedFill;
            case AVAILABLE:
                return availableFill;
            case EXCLUDED:
                return excludedFill;
            default:
                return lockedFill;
        }
    }

    /** {@code null}, when no stroke is set. */
    public Color getStroke(GraphLinkState state) {
        switch (state) {
            case UNLOCKED:
                return unlockedStroke;
            case AVAILABLE:
                return availableStroke;
            case EXCLUDED:
                return excludedStroke;
            default:
                return lockedStroke;
        }
    }

}
