package dev.matswuuu.simulator.element.graph;

import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.visual.display.Display;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

/**
 * Graph node renderer extracted from {@code wada-mod.jar}
 * ({@code h.b.c} node element + {@code h.b.e} node visuals).
 *
 * <p>Wada composition, in order:
 * <ol>
 * <li>frame {@link Image} sized to the node (default 96px) with a
 * {@code 0.1}-of-node outline, texture picked from the element's own
 * {@link GraphNodeFrames} by {@link GraphNodeState};</li>
 * <li>icon holder {@link Container} at {@code 0.65} of node size, with the
 * center icon {@link CompoundDisplay} inside it;</li>
 * <li>state dim: the icon drops to {@code 0.75} alpha while the node is locked
 * or excluded, so an inert node reads as inert without touching the frame.</li>
 * </ol>
 *
 * <p>A plain container, as in wada. Wada tints the frame on hover, but only for
 * nodes without a frame texture ({@code h.b.e#h}), so a framed node — the
 * normal case — gets no hover tint there either; the node's tooltip keeps hover
 * interactive through {@code setTooltip}.
 */
public class GraphNodeElement extends Container {

    private static final double DEFAULT_SIZE = 96;
    private static final double ICON_SCALE = 0.65;
    private static final double FRAME_OUTLINE = 0.1;
    private static final double DIMMED_ICON_ALPHA = 0.75;
    private static final double AFFORDABLE_BASE = 0.9;
    private static final double AFFORDABLE_PULSE = 0.2;

    private final Image frameImage = new Image();
    private final Container iconHolder = new Container();
    private final CompoundDisplay iconDisplay = new CompoundDisplay();

    @Getter
    private GraphNodeState state = GraphNodeState.LOCKED;
    private GraphNodeFrames ownFrames = new GraphNodeFrames();

    private double pulseTime;

    public GraphNodeElement() {
        frameImage.setOriginAndAlign(Relative.CENTER);
        iconHolder.setOriginAndAlign(Relative.CENTER);
        iconDisplay.setOriginAndAlign(Relative.CENTER);
        iconHolder.addChild(iconDisplay);
        addChild(frameImage, iconHolder);
        setSize(new V3(DEFAULT_SIZE, DEFAULT_SIZE));
        refresh();
    }

    /**
     * {@inheritDoc}
     *
     * <p>{@link Container#clone()} copies onto a plain container, so the default
     * would return a {@link Container}. Clearing first stops the copied children
     * from stacking on top of the ones the fresh node already built.
     */
    @Override
    public GraphNodeElement clone() {
        GraphNodeElement copy = new GraphNodeElement();
        copy.clearChildren();
        this.copy(copy);
        return copy;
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
        V3 size = getSize();
        frameImage.setSize(size).setOutline(size.getX() * FRAME_OUTLINE);
        double iconSize = Math.min(size.getX(), size.getY()) * ICON_SCALE;
        iconHolder.setSize(new V3(iconSize, iconSize));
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
        frameImage.setColor(Palette.WHITE);
        iconDisplay.setAlpha(isDimmed() ? DIMMED_ICON_ALPHA : 1.0);
        layoutChildren();
    }

    private boolean isDimmed() {
        return state == GraphNodeState.LOCKED || state == GraphNodeState.EXCLUDED;
    }

}
