package dev.matswuuu.simulator.element.graph;

import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.visual.display.Display;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.button.AbstractButton;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

/**
 * Graph node renderer extracted from {@code wada-mod.jar}
 * ({@code h.b.c} node element + {@code h.b.e} node visuals).
 *
 * <p>Wada composition, in order:
 * <ol>
 * <li>frame {@code Image} sized to the node (default 96px), texture picked from
 * the element's own {@link GraphNodeFrames} by {@link GraphNodeState};</li>
 * <li>center icon {@code Image} at {@code 0.65} of node size;</li>
 * <li>state tints: {@code 0.75} frame dim for locked, {@code 0.9 + 0.2} pulse
 * highlight for affordable nodes.</li>
 * </ol>
 *
 * <p>The node is an {@link AbstractButton}, so the body fill behind the frame
 * texture carries the server-configured button colors and reacts to hover and
 * press. Locked and excluded nodes are driven non-active, which drops them onto
 * the non-active color.
 */
public class GraphNodeElement extends AbstractButton<GraphNodeElement> {

    private static final double DEFAULT_SIZE = 96;
    private static final double ICON_SCALE = 0.65;
    private static final double LOCKED_CONTENT_DIM = 0.75;
    private static final double AFFORDABLE_BASE = 0.9;
    private static final double AFFORDABLE_PULSE = 0.2;

    private final Image frameImage = new Image();
    private final CompoundDisplay iconDisplay = new CompoundDisplay();

    private GraphNodeKind kind = GraphNodeKind.NORMAL;
    @Getter
    private GraphNodeState state = GraphNodeState.LOCKED;
    private GraphNodeFrames ownFrames = new GraphNodeFrames();

    private double pulseTime;

    public GraphNodeElement() {
        // Nodes register a tooltip but no click action, so the inherited click sound would fire for nothing.
        setPlaySound(false);
        textElement.setEnabled(false);
        frameImage.setOriginAndAlign(Relative.CENTER);
        iconDisplay.setOriginAndAlign(Relative.CENTER);
        addChild(frameImage, iconDisplay);
        setSize(new V3(DEFAULT_SIZE, DEFAULT_SIZE));
        refresh();
    }

    /**
     * {@inheritDoc}
     *
     * <p>AbstractElement's default casts a plain container to this type, which would
     * throw. Clearing first stops the copied children from stacking on top of the
     * ones the fresh node already built.
     */
    @Override
    public GraphNodeElement clone() {
        GraphNodeElement copy = new GraphNodeElement();
        copy.clearChildren();
        return this.copy(copy);
    }

    public GraphNodeElement setKind(GraphNodeKind kind) {
        this.kind = kind;
        refresh();
        return this;
    }

    public GraphNodeElement setState(GraphNodeState state) {
        this.state = state;
        refresh();
        return this;
    }

    public GraphNodeElement setDisplay(Display display) {
        if (display == null) {
            iconDisplay.setEnabled(false);
        } else {
            iconDisplay.setEnabled(true);
            iconDisplay.apply(display);
        }
        return this;
    }

    public GraphNodeElement setFrames(GraphNodeFrames frames) {
        this.ownFrames = frames;
        refresh();
        return this;
    }

    /** Advances the affordable pulse highlight. Call every frame. */
    public void tick(double deltaSeconds) {
        if (deltaSeconds <= 0) {
            return;
        }
        if (state == GraphNodeState.AFFORDABLE) {
            pulseTime += deltaSeconds;
            double pulse = AFFORDABLE_BASE + AFFORDABLE_PULSE * (0.5 + 0.5 * Math.sin(pulseTime * 4));
            frameImage.setColor(new Color(1, 1, 1, pulse * getAbsoluteAlpha()));
        }
    }

    @Override
    public GraphNodeElement setSize(V3 size) {
        super.setSize(size);
        layoutChildren();
        return this;
    }

    private void layoutChildren() {
        // AbstractButton's constructor calls the overridable setSize before these fields are assigned.
        if (frameImage == null) {
            return;
        }
        V3 size = getSize();
        frameImage.setSize(size);
        double iconSize = Math.min(size.getX(), size.getY()) * ICON_SCALE;
        iconDisplay.setSize(new V3(iconSize, iconSize));
    }

    private void refresh() {
        String frameTexture = ownFrames.frameFor(state);
        if (frameTexture == null || frameTexture.isEmpty()) {
            frameImage.setEnabled(false);
        } else {
            frameImage.setEnabled(true);
            frameImage.setTexture(ResourceLocation.of(frameTexture));
        }

        switch (state) {
            case LOCKED:
                frameImage.setColor(new Color(1, 1, 1, LOCKED_CONTENT_DIM));
                break;
            default:
                frameImage.setColor(Palette.WHITE);
                break;
        }
        refreshActive();
        layoutChildren();
    }

    /**
     * Locked and excluded nodes drop onto the button's non-active color, which
     * also removes their hover and press feedback.
     */
    private void refreshActive() {
        setActiveInstant(state != GraphNodeState.LOCKED && state != GraphNodeState.EXCLUDED);
    }

}
