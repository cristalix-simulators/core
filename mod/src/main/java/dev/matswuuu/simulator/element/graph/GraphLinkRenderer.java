package dev.matswuuu.simulator.element.graph;

import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;
import org.lwjgl.opengl.GL11;

import java.util.Collections;
import java.util.List;

/**
 * Segmented graph link renderer extracted from {@code wada-mod.jar}
 * ({@code h.c.c} + {@code h.b.b}).
 *
 * <p>Wada draws every connection as small squares along the parent-child
 * vector: segment size {@code 3.0 + width}, link width from node size,
 * animated dash offset ({@code 0.02/sec}) for links leading to available nodes,
 * two passes per frame (stroke pass, then fill pass) with per-state colors.
 *
 * <p>Two routes are available. {@link #renderLinks(List, double, double)} lays
 * squares along the direct parent-child vector. {@link #renderOrthogonalLinks(List, double, double)}
 * lays them along a 90 degree path instead: node pairs that share an axis still
 * render as a single straight leg, while angled pairs leave the parent
 * vertically, turn at the child's row, and enter horizontally, with a corner
 * square filling the turn.
 *
 * <p>Use with {@link dev.matswuuu.simulator.element.tree.DraggableContainer}:
 * {@code container.setLineRenderer(GraphLinkRenderer::render)} is not direct
 * because this renderer needs link state; instead build {@link Link} lists from
 * your tree model and call {@link #renderLinks(List, double, double)} inside a
 * {@code PreRenderEvent}, or map each container connection to a {@link Link}.
 */
@Getter
public final class GraphLinkRenderer {

    private static final double SEGMENT_BASE = 3.0;
    private static final double AXIS_EPSILON = 1e-6;

    private double animationOffset;

    /**
     * Advances dash animation. Call every frame with {@code deltaSeconds}.
     */
    public void tick(double deltaSeconds) {
        if (deltaSeconds <= 0) {
            return;
        }
        animationOffset -= 0.02 * deltaSeconds;
        if (animationOffset <= 0) {
            animationOffset += 1.0;
        }
    }

    /**
     * Renders stroke pass first, then fill pass, mirroring wada's two loops.
     *
     * @param links      link models with resolved colors
     * @param alpha      global alpha multiplier (menu fade)
     * @param widthScale extra width added to the 3px segment base
     */
    public void renderLinks(List<Link> links, double alpha, double widthScale) {
        render(links, alpha, widthScale, false);
    }

    /**
     * Renders stroke pass first, then fill pass, laying squares along a 90 degree
     * path instead of the direct parent-child vector.
     *
     * @param links      link models with resolved colors
     * @param alpha      global alpha multiplier (menu fade)
     * @param widthScale extra width added to the 3px segment base
     */
    public void renderOrthogonalLinks(List<Link> links, double alpha, double widthScale) {
        render(links, alpha, widthScale, true);
    }

    private void render(List<Link> links, double alpha, double widthScale, boolean orthogonal) {
        if (links == null || links.isEmpty()) {
            return;
        }
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableTexture2D();

        Tessellator tessellator = Enginex.getTessellator();
        BufferBuilder buffer = tessellator.getBufferBuilder();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (Link link : links) {
            if (link == null || link.stroke == null) {
                continue;
            }
            emitPass(buffer, link, link.stroke, alpha, widthScale + 1.5, orthogonal);
        }
        for (Link link : links) {
            if (link == null || link.fill == null) {
                continue;
            }
            emitPass(buffer, link, link.fill, alpha, widthScale, orthogonal);
        }
        tessellator.draw();

        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.color(1, 1, 1, 1);
    }

    private void emitPass(BufferBuilder buffer, Link link, Color color, double alpha, double width, boolean orthogonal) {
        double segment = SEGMENT_BASE + width;
        // Per-vertex color like wada h/c/c; global GlStateManager color does not reach these quads.
        int[] rgba = vertexRgba(color, alpha, link.alpha);
        if (orthogonal) {
            emitOrthogonal(buffer, link, segment, rgba);
        } else {
            emitStraight(buffer, link, segment, rgba);
        }
    }

    private void emitStraight(BufferBuilder buffer, Link link, double segment, int[] rgba) {
        emitLeg(buffer, link.startX, link.startY, link.endX, link.endY, segment, link, rgba, false);
    }

    private void emitOrthogonal(BufferBuilder buffer, Link link, double segment, int[] rgba) {
        double startX = link.startX;
        double startY = link.startY;
        double endX = link.endX;
        double endY = link.endY;
        if (Math.abs(endX - startX) <= AXIS_EPSILON) {
            endX = startX;
        } else if (Math.abs(endY - startY) <= AXIS_EPSILON) {
            endY = startY;
        }
        if (endX == startX || endY == startY) {
            emitLeg(buffer, startX, startY, endX, endY, segment, link, rgba, false);
            return;
        }
        double cornerX = startX;
        double cornerY = endY;
        emitLeg(buffer, startX, startY, cornerX, cornerY, segment, link, rgba, false);
        emitLeg(buffer, cornerX, cornerY, endX, endY, segment, link, rgba, true);
        emitQuad(buffer, cornerX, cornerY, segment, rgba);
    }

    private void emitLeg(BufferBuilder buffer, double fromX, double fromY, double toX, double toY,
                         double segment, Link link, int[] rgba, boolean skipStart) {
        double vectorX = toX - fromX;
        double vectorY = toY - fromY;
        double length = Math.sqrt(vectorX * vectorX + vectorY * vectorY);
        if (length <= 0) {
            return;
        }
        int count = segmentCount(length, segment, link.divisor);
        if (count <= 0) {
            return;
        }
        double stepX = vectorX / count;
        double stepY = vectorY / count;
        double offset = link.animated ? animationOffset : 0.0;
        for (int i = skipStart ? 1 : 0; i < count; i++) {
            emitQuad(buffer, fromX + stepX * (i + offset), fromY + stepY * (i + offset), segment, rgba);
        }
    }

    private static void emitQuad(BufferBuilder buffer, double x, double y, double size, int[] rgba) {
        double half = size / 2.0;
        buffer.pos(x - half, y + half, 0).color(rgba[0], rgba[1], rgba[2], rgba[3]).endVertex();
        buffer.pos(x + half, y + half, 0).color(rgba[0], rgba[1], rgba[2], rgba[3]).endVertex();
        buffer.pos(x + half, y - half, 0).color(rgba[0], rgba[1], rgba[2], rgba[3]).endVertex();
        buffer.pos(x - half, y - half, 0).color(rgba[0], rgba[1], rgba[2], rgba[3]).endVertex();
    }

    static int segmentCount(double length, double segment, double divisor) {
        return (int) (length / Math.max(1.0, divisor <= 0 ? segment : divisor));
    }

    static int[] vertexRgba(Color color, double alpha, double linkAlpha) {
        return new int[]{
                color.getIntR(),
                color.getIntG(),
                color.getIntB(),
                (int) (color.getIntAlpha() * alpha * linkAlpha)
        };
    }

    /**
     * Minimal link model with pre-resolved wada-style colors.
     */
    public static class Link {

        public final double startX;
        public final double startY;
        public final double endX;
        public final double endY;
        public Color fill;
        public Color stroke;
        public double alpha = 1.0;
        public double divisor;
        public boolean animated;

        public Link(double startX, double startY, double endX, double endY) {
            this.startX = startX;
            this.startY = startY;
            this.endX = endX;
            this.endY = endY;
        }

    }

}
