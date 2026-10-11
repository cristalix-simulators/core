package dev.matswuuu.simulator.element.graph;

import dev.matswuuu.simulator.visual.display.Display;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.event.HoverEvent;
import gg.cristalix.enginex.manager.InteractionManager;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

/**
 * A node of a graph, purely visual. The consumer builds it, puts it in a state, hands it
 * a frame set, an icon and a size, then only ticks and culls it. The look reacts to the
 * state in four ways:
 * <ul>
 * <li>the plate alpha follows the state, from {@code MAXED} opaque down to
 * {@code LOCKED} nearly transparent;</li>
 * <li>the frame texture is resolved from the node's own {@link GraphNodeFrames}, through
 * the fallbacks those frames describe;</li>
 * <li>the icon dims while the node is {@code LOCKED} or {@code EXCLUDED}, so an inert
 * node reads as inert without touching the frame;</li>
 * <li>{@code AFFORDABLE} pulses, and only then: a pulse on a node the viewer cannot act
 * on would be a false promise.</li>
 * </ul>
 *
 * <p>One thing does not come from the state: {@link #setOnPath(boolean)} marks the node as
 * part of a chain the consumer resolved — {@link GraphPathFinder} walks one back from a node
 * to the first completed quest — and the skin answers it by painting the open frame and
 * holding a white outline. Which nodes are on a chain, and when that changes, is entirely the
 * consumer's; here it is a switch.
 *
 * <p><b>Not ported.</b> The original was welded to its screen, and none of that is here:
 * <ul>
 * <li>the screen itself, and with it every {@code getStyle()}, {@code getTexts()},
 * {@code getAvailablePoints()}, {@code isClickAllowed()} and request call: a node draws a
 * node, the screen owns the state behind it;</li>
 * <li>the whole click block, the pending flag and the refund and upgrade result
 * handlers: what a click on a node means is the consumer's own, it may not mean anything
 * at all;</li>
 * <li>the size multiplier per node kind: a kind is a talent concept, and the consumer
 * hands over the size it wants;</li>
 * <li>the tooltip assembly: the consumer attaches its own tooltip to this element.</li>
 * </ul>
 */
public class GraphNodeElement extends Container {

    /** Margin past the panel edge where a node is still drawn, in screen units. */
    public static final double CULL_MARGIN = 120;

    /** Radians the affordable pulse advances per second. */
    private static final double PULSE_SPEED = 0.045;

    private final GraphNodeSkin skin;

    @Getter
    private GraphNodeState state = GraphNodeState.LOCKED;

    @Getter
    private GraphNodeFrames frames;

    /** The icon, {@code null} while the node has none. */
    @Getter
    private Display display;

    @Getter
    private boolean visibleOnScreen = true;

    private double pulsePhase;

    public GraphNodeElement() {
        // Load-bearing: the link renderer and the background halos both read getPos() as
        // the node centre, so it must stay the centre of the box.
        setOrigin(Relative.CENTER);

        // The element is both the container the children are built into and the element
        // the skin reads its state, frames, icon and size back from.
        this.skin = new GraphNodeSkin(this, this);

        registerEvent(HoverEvent.class, event -> skin.setHovered(event.isHover()));
        applyState();
    }

    public GraphNodeElement setState(GraphNodeState state) {
        // Normalised here so getState() is safe to read from anywhere, the package included:
        // the link renderer and the background halos both dereference it unguarded, and a
        // node starts out closed rather than absent.
        this.state = state == null ? GraphNodeState.LOCKED : state;
        applyState();
        return this;
    }

    /**
     * @param frames the frame set of this node, {@code null} clears it and leaves the
     *               plate as the only backing
     */
    public GraphNodeElement setFrames(GraphNodeFrames frames) {
        this.frames = frames;
        applyState();
        return this;
    }

    /** @param display the icon to draw, {@code null} for a node without one */
    public GraphNodeElement setDisplay(Display display) {
        this.display = display;
        applyState();
        return this;
    }

    public GraphNodeElement setPlateColor(Color color) {
        skin.setPlateColor(color);
        return this;
    }

    /**
     * Marks the node as part of the chain the consumer is pointing at. Call it again for the
     * node that came off the chain, otherwise the outline stays up on it.
     */
    public GraphNodeElement setOnPath(boolean onPath) {
        skin.setOnPath(onPath);
        return this;
    }

    /** Re-resolves the look from the state, the frames and the icon the element holds now. */
    public void applyState() {
        skin.applyState();
    }

    /**
     * Advances the affordable pulse. The phase lives here and the highlight itself is
     * drawn by the skin, which also decides whether the current state pulses at all.
     */
    public void tick(double deltaSeconds) {
        if (deltaSeconds <= 0) {
            return;
        }

        pulsePhase += PULSE_SPEED * deltaSeconds;
        if (pulsePhase > Math.PI * 2) {
            pulsePhase -= Math.PI * 2;
        }
        skin.applyPulse((Math.sin(pulsePhase) + 1) / 2);
    }

    /**
     * Marks the node visible or not against the viewport box, so a large graph does not
     * pay for the nodes nobody can see. The half extents are the viewport half size plus
     * {@link #CULL_MARGIN}, which the consumer adds itself, the canvas position is the
     * panned offset of the node plane and the scale is its zoom.
     */
    public void updateVisibility(double halfWidth, double halfHeight, V3 canvasPos, double scale) {
        double size = getSize().getX() * scale;
        double screenX = canvasPos.getX() + getPos().getX() * scale;
        double screenY = canvasPos.getY() + getPos().getY() * scale;

        visibleOnScreen = screenX + size > -halfWidth
                && screenX - size < halfWidth
                && screenY + size > -halfHeight
                && screenY - size < halfHeight;
    }

    /** The six argument version has to be overridden: the parent does not call the short one. */
    @Override
    public void transformAndRender(AbstractElement<?> parent, double partialTicks, double mouseX, double mouseY,
                                   boolean isInteractive, InteractionManager interactionManager) {
        if (!visibleOnScreen) {
            // A culled node is not polled by the engine, the hover does not lift on its own.
            setHoverState(false);
            return;
        }
        super.transformAndRender(parent, partialTicks, mouseX, mouseY, isInteractive, interactionManager);
    }

    /**
     * {@inheritDoc}
     *
     * <p>The consumer assigns the size after the element is built: its node factory
     * chains the id, the position, the size and the rotation onto the element it gets
     * back, and only then is it on screen. The skin is laid out from here so the ported
     * "size goes into the constructor" assumption does not come along.
     */
    @Override
    public GraphNodeElement setSize(V3 size) {
        super.setSize(size);
        skin.layout();
        return this;
    }
}
