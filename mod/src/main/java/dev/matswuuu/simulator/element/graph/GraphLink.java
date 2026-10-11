package dev.matswuuu.simulator.element.graph;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import lombok.Getter;

/**
 * A parent to child connection between two graph nodes. Holds the resolved colours and
 * the dot spacing the link renderer draws it with; the geometry itself is left to the
 * renderer, which walks the two node elements.
 *
 * <p>A link has no state of its own: its look is derived from <b>both</b> ends, not from
 * the child alone, and an exclusion on either end closes the whole link. The colours come
 * out of {@link GraphLinkColors} by reference, whose defaults are the shared
 * {@link Palette} constants, so a consumer that mutates a colour it got back corrupts the
 * palette for every other graph; {@link #refresh(GraphStyle)} clones before a link holds
 * on to it, and that is the only place the aliasing is broken.
 *
 * <p>One call bypasses those state colours altogether,
 * {@link #refresh(GraphStyle, boolean)} with {@code highlighted}, which paints the link white
 * on a black stroke at the dot spacing of a finished link. That is the link as a part of the
 * chain {@link GraphPathFinder} resolved, and it cannot come out of the state colours: a
 * chain crosses states by definition — its bottom end is completed and its top end is not —
 * so the fill of any single link in it would misreport the chain, and a stroke is what keeps
 * a white line from vanishing into a light background.
 */
@Getter
public class GraphLink {

    /** Distance between two dots while at least one end is still free. */
    private static final double DOT_STEP = 15;
    /** Tighter dots once both ends are taken: the link is done, so it reads as quiet. */
    private static final double DOT_STEP_TAKEN = 12;

    private final GraphNodeElement child;
    private final GraphNodeElement parent;

    private Color color = AbstractMenu.GRAPH_LOCKED;

    /** {@code null} — fill only. */
    private Color strokeColor;

    private double dotStep;
    private boolean animated;

    /**
     * How much of the link is drawn, from {@code 0} to {@code 1}, {@code 1} being the
     * whole line. A link grows out of its parent towards its child, so below {@code 1}
     * the renderer pulls the child end back onto the parent, and {@code 0} collapses the
     * link onto the parent and draws nothing. A consumer animates it up from {@code 0}
     * when it opens a branch.
     *
     * <p>{@link #refresh(GraphStyle)} never touches it, it is owned by the consumer.
     */
    private double progress = 1;

    public GraphLink(GraphNodeElement child, GraphNodeElement parent) {
        this.child = child;
        this.parent = parent;
    }

    /**
     * The state of the link follows its two ends: excluded on either end wins, then both
     * ends taken, then one end taken, otherwise nothing is unlocked yet.
     */
    private GraphLinkState resolveState(GraphNodeState childState, GraphNodeState parentState, boolean bothTaken) {
        if (childState == GraphNodeState.EXCLUDED || parentState == GraphNodeState.EXCLUDED) {
            return GraphLinkState.EXCLUDED;
        }
        if (bothTaken) {
            return GraphLinkState.UNLOCKED;
        }
        if (parentState.isTaken() || childState.isTaken()) {
            return GraphLinkState.AVAILABLE;
        }
        return GraphLinkState.LOCKED;
    }

    /**
     * Resolves the colours, the dot spacing and whether the dots crawl from the current
     * state of the two nodes. Call it again after either node changed state.
     */
    public void refresh(GraphStyle style) {
        refresh(style, false);
    }

    /**
     * The same resolution with the chain highlight on top of it.
     *
     * @param highlighted whether this link is part of the chain the consumer is pointing
     *                    at, which wins over everything the states below resolve to
     */
    public void refresh(GraphStyle style, boolean highlighted) {
        GraphNodeState childState = stateOf(child);
        GraphNodeState parentState = stateOf(parent);
        boolean bothTaken = childState.isTaken() && parentState.isTaken();

        // The chain reads as one line whatever states it crosses, so it gets its own colour
        // rather than one of the four state fills. The dot spacing is the finished one
        // because every link in the chain is walked by the viewer, and the crawl keeps its
        // direction rule: the dots only run where the player can act next.
        if (highlighted) {
            this.color = AbstractMenu.GRAPH_LINK_SELECTED.clone();
            this.strokeColor = AbstractMenu.GRAPH_LINK_STROKE.clone();
            this.dotStep = DOT_STEP_TAKEN;
            this.animated = parentState.isTaken() && !childState.isTaken();
            return;
        }

        GraphLinkColors linkColors = style.getLinkColors();
        GraphLinkState linkState = resolveState(childState, parentState, bothTaken);

        this.color = linkColors.getFill(linkState).clone();

        Color stroke = linkColors.getStroke(linkState);
        this.strokeColor = stroke == null ? null : stroke.clone();
        this.dotStep = bothTaken ? DOT_STEP_TAKEN : DOT_STEP;
        // The dots run towards the end the player can act on, so only a link whose parent
        // is taken and whose child is not crawls. This direction is the donor's.
        this.animated = parentState.isTaken() && !childState.isTaken();
    }

    /**
     * A link can be built around a node whose state a foreign consumer never set, so a
     * missing state is read as the closed one here as well. {@link GraphNodeElement}
     * normalises it too; this is the belt to that braces.
     */
    private static GraphNodeState stateOf(GraphNodeElement node) {
        GraphNodeState state = node.getState();
        return state == null ? GraphNodeState.LOCKED : state;
    }

    /** A link is drawn while at least one of its two ends is still on screen. */
    public boolean isVisible() {
        return child.isVisibleOnScreen() || parent.isVisibleOnScreen();
    }

    public void setProgress(double progress) {
        this.progress = progress;
    }

}
