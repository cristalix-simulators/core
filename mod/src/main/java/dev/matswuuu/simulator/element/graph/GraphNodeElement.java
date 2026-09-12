package dev.matswuuu.simulator.element.graph;

import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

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
 * <li>rank badge {@code Text} ({@code "current/max"}) at {@code 0.12} node size,
 * scaled {@code 1.2};</li>
 * <li>state overlays: {@code 0.55} grey dim for locked/excluded,
 * {@code 0.75} content dim for locked, {@code 0.9 + 0.2} pulse highlight for
 * affordable nodes.</li>
 * </ol>
 */
public class GraphNodeElement extends Container {

    private static final double DEFAULT_SIZE = 96.0;
    private static final double ICON_SCALE = 0.65;
    private static final double RANK_HEIGHT_SCALE = 0.12;
    private static final double RANK_TEXT_SCALE = 1.2;
    private static final double LOCKED_DIM = 0.55;
    private static final double LOCKED_CONTENT_DIM = 0.75;
    private static final double AFFORDABLE_BASE = 0.9;
    private static final double AFFORDABLE_PULSE = 0.2;

    private final Image frameImage = new Image();
    private final Image iconImage = new Image();
    private final Rectangle dimOverlay = new Rectangle();
    private final Text rankText = new Text();

    private GraphNodeKind kind = GraphNodeKind.NORMAL;
    private GraphNodeState state = GraphNodeState.LOCKED;
    private final GraphNodeFrames ownFrames = new GraphNodeFrames();
    private final Map<GraphNodeKind, GraphNodeFrames> styleFrames =
            new EnumMap<GraphNodeKind, GraphNodeFrames>(GraphNodeKind.class);

    private int rank;
    private int maxRank = 1;
    private double pulseTime;

    public GraphNodeElement() {
        frameImage.setOriginAndAlign(Relative.CENTER);
        iconImage.setOriginAndAlign(Relative.CENTER);
        dimOverlay.setOriginAndAlign(Relative.CENTER);
        dimOverlay.setEnabled(false);
        rankText.setOriginAndAlign(Relative.CENTER);
        addChild(frameImage, iconImage, dimOverlay, rankText);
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

    public GraphNodeElement setRank(int rank, int maxRank) {
        this.rank = Math.max(0, rank);
        this.maxRank = Math.max(1, maxRank);
        refresh();
        return this;
    }

    public GraphNodeElement setIcon(String texture) {
        if (texture == null || texture.isEmpty()) {
            iconImage.setEnabled(false);
        } else {
            iconImage.setEnabled(true);
            iconImage.setTexture(ResourceLocation.of(texture));
        }
        return this;
    }

    public GraphNodeElement setIcon(ResourceLocation texture) {
        if (texture == null) {
            iconImage.setEnabled(false);
        } else {
            iconImage.setEnabled(true);
            iconImage.setTexture(texture);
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
            double pulse = AFFORDABLE_BASE + AFFORDABLE_PULSE * (0.5 + 0.5 * Math.sin(pulseTime * 4.0));
            frameImage.setColor(new Color(1.0, 1.0, 1.0, pulse * getAbsoluteAlpha()));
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
        if (size == null) {
            return;
        }
        frameImage.setSize(size);
        double iconSize = Math.min(size.getX(), size.getY()) * ICON_SCALE;
        iconImage.setSize(new V3(iconSize, iconSize));
        dimOverlay.setSize(size);
        double rankHeight = Math.max(10.0, size.getY() * RANK_HEIGHT_SCALE * RANK_TEXT_SCALE);
        rankText.setSize(new V3(size.getX(), rankHeight));
        rankText.setPos(new V3(0, size.getY() / 2.0 - rankHeight / 2.0 + 2.0));
    }

    private void refresh() {
        String frameTexture = resolveFrameTexture();
        if (frameTexture == null || frameTexture.isEmpty()) {
            frameImage.setEnabled(false);
        } else {
            frameImage.setEnabled(true);
            frameImage.setTexture(ResourceLocation.of(frameTexture));
        }

        if (maxRank > 1 && kind.isPurchasable()) {
            rankText.setEnabled(true);
            rankText.setValue(rank + "/" + maxRank);
        } else {
            rankText.setEnabled(false);
        }

        switch (state) {
            case LOCKED:
                iconImage.setGrayScale(true);
                iconImage.setColor(new Color(1.0, 1.0, 1.0, LOCKED_CONTENT_DIM));
                frameImage.setColor(new Color(1.0, 1.0, 1.0, LOCKED_CONTENT_DIM));
                dimOverlay.setEnabled(true);
                dimOverlay.setColor(Palette.BLACK.alpha(LOCKED_DIM));
                break;
            case EXCLUDED:
                iconImage.setGrayScale(true);
                iconImage.setColor(new Color(1.0, 1.0, 1.0, LOCKED_CONTENT_DIM));
                frameImage.setColor(Palette.WHITE);
                dimOverlay.setEnabled(true);
                dimOverlay.setColor(Palette.BLACK.alpha(LOCKED_DIM));
                break;
            case AVAILABLE:
                iconImage.setGrayScale(false);
                iconImage.setColor(Palette.WHITE);
                frameImage.setColor(Palette.WHITE);
                dimOverlay.setEnabled(false);
                break;
            case AFFORDABLE:
                iconImage.setGrayScale(false);
                iconImage.setColor(Palette.WHITE);
                frameImage.setColor(Palette.WHITE);
                dimOverlay.setEnabled(false);
                break;
            case PARTIAL:
            case MAXED:
                iconImage.setGrayScale(false);
                iconImage.setColor(Palette.WHITE);
                frameImage.setColor(Palette.WHITE);
                dimOverlay.setEnabled(false);
                break;
            default:
                iconImage.setGrayScale(false);
                dimOverlay.setEnabled(false);
                break;
        }
        if (kind == GraphNodeKind.DECORATION) {
            rankText.setEnabled(false);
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
