package dev.matswuuu.simulator.element.graph;

import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

import java.util.EnumMap;
import java.util.Map;

/**
 * Graph node renderer extracted from {@code wada-mod.jar}
 * ({@code h.b.c} node element + {@code h.b.e} node visuals).
 *
 * <p>Wada composition, in order:
 * <ol>
 * <li>frame {@code Image} sized to the node (default 96px), texture picked from
 * {@link GraphNodeFrames} by {@link GraphNodeState} and {@link GraphNodeKind};</li>
 * <li>center icon {@code Image} at {@code 0.65} of node size;</li>
 * <li>state overlays: {@code 0.55} grey dim for locked/excluded,
 * {@code 0.75} content dim for locked, {@code 0.9 + 0.2} pulse highlight for
 * affordable nodes.</li>
 * </ol>
 */
public class GraphNodeElement extends CarvedRectangle {

    private static final double DEFAULT_SIZE = 96;
    private static final double ICON_SCALE = 0.65;
    private static final double LOCKED_DIM = 0.55;
    private static final double LOCKED_CONTENT_DIM = 0.75;
    private static final double AFFORDABLE_BASE = 0.9;
    private static final double AFFORDABLE_PULSE = 0.2;

    private final Image frameImage = new Image();
    private final CompoundDisplay iconDisplay = new CompoundDisplay();
    private final Rectangle dimOverlay = new Rectangle();

    private GraphNodeKind kind = GraphNodeKind.NORMAL;
    @Getter
    private GraphNodeState state = GraphNodeState.LOCKED;
    private final GraphNodeFrames ownFrames = new GraphNodeFrames();
    private final Map<GraphNodeKind, GraphNodeFrames> styleFrames = new EnumMap<>(GraphNodeKind.class);

    private double pulseTime;

    public GraphNodeElement() {
        frameImage.setOriginAndAlign(Relative.CENTER);
        iconDisplay.setOriginAndAlign(Relative.CENTER);
        dimOverlay.setOriginAndAlign(Relative.CENTER);
        dimOverlay.setEnabled(false);
        addChild(frameImage, iconDisplay, dimOverlay);
        setSize(new V3(DEFAULT_SIZE, DEFAULT_SIZE));
        refresh();
    }

    public GraphNodeElement setKind(GraphNodeKind kind) {
        this.kind = kind == null ? GraphNodeKind.NORMAL : kind;
        refresh();
        return this;
    }

    public GraphNodeElement setState(GraphNodeState state) {
        this.state = state == null ? GraphNodeState.LOCKED : state;
        refresh();
        return this;
    }

    public GraphNodeElement setIcon(Display display) {
        if (display == null) {
            iconDisplay.setEnabled(false);
        } else {
            iconDisplay.setEnabled(true);
            iconDisplay.apply(display);
        }
        return this;
    }

    public GraphNodeElement setFrames(GraphNodeFrames frames) {
        ownFrames.setLocked(frames == null ? null : frames.getLocked());
        ownFrames.setExcluded(frames == null ? null : frames.getExcluded());
        ownFrames.setAvailable(frames == null ? null : frames.getAvailable());
        ownFrames.setAffordable(frames == null ? null : frames.getAffordable());
        ownFrames.setUnlocked(frames == null ? null : frames.getUnlocked());
        refresh();
        return this;
    }

    public GraphNodeElement setStyleFrames(GraphNodeKind kind, GraphNodeFrames frames) {
        if (kind != null && frames != null) {
            styleFrames.put(kind, frames);
        }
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

    private void applyIconTint(boolean grayScale, Color color) {
        Image image = iconDisplay.getImage();
        if (image != null) {
            image.setGrayScale(grayScale);
            image.setColor(color);
        }
    }

    private void layoutChildren() {
        V3 size = getSize();
        frameImage.setSize(size);
        double iconSize = Math.min(size.getX(), size.getY()) * ICON_SCALE;
        iconDisplay.setSize(new V3(iconSize, iconSize));
        dimOverlay.setSize(size);
    }

    private void refresh() {
        String frameTexture = resolveFrameTexture();
        if (frameTexture == null || frameTexture.isEmpty()) {
            frameImage.setEnabled(false);
        } else {
            frameImage.setEnabled(true);
            frameImage.setTexture(ResourceLocation.of(frameTexture));
        }

        switch (state) {
            case LOCKED:
                applyIconTint(true, new Color(1, 1, 1, LOCKED_CONTENT_DIM));
                frameImage.setColor(new Color(1, 1, 1, LOCKED_CONTENT_DIM));
                dimOverlay.setEnabled(true);
                dimOverlay.setColor(Palette.BLACK.alpha(LOCKED_DIM));
                break;
            case EXCLUDED:
                applyIconTint(true, new Color(1, 1, 1, LOCKED_CONTENT_DIM));
                frameImage.setColor(Palette.WHITE);
                dimOverlay.setEnabled(true);
                dimOverlay.setColor(Palette.BLACK.alpha(LOCKED_DIM));
                break;
            case AVAILABLE:
            case PARTIAL:
            case MAXED:
                applyIconTint(false, Palette.WHITE);
                frameImage.setColor(Palette.WHITE);
                dimOverlay.setEnabled(false);
                break;
            case AFFORDABLE:
                applyIconTint(false, Palette.WHITE);
                frameImage.setColor(Palette.WHITE);
                dimOverlay.setEnabled(false);
                break;
            default:
                applyIconTint(false, Palette.WHITE);
                dimOverlay.setEnabled(false);
                break;
        }
        if (kind == GraphNodeKind.DECORATION) {
            dimOverlay.setEnabled(false);
        }
        layoutChildren();
    }

    private String resolveFrameTexture() {
        String own = ownFrames.frameFor(state);
        if (own != null && !own.isEmpty()) {
            return own;
        }
        GraphNodeFrames styled = styleFrames.get(kind);
        if (styled != null) {
            String texture = styled.frameFor(state);
            if (texture != null && !texture.isEmpty()) {
                return texture;
            }
        }
        return null;
    }
}
