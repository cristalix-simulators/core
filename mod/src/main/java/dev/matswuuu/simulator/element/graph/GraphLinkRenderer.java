package dev.matswuuu.simulator.element.graph;

import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.math.V3;
import org.lwjgl.opengl.GL11;

import java.util.List;

/**
 * Segmented graph link renderer extracted from {@code wada-mod.jar}
 * ({@code h.c.c} + {@code h.b.b}).
 *
 * <p>Wada draws every connection as small squares along the parent-child vector:
 * segment size {@code 3.0 + width}, link width from node size, animated dash offset
 * ({@code 0.02/sec}) for links leading to available nodes, two passes per frame
 * (stroke pass, then fill pass) with per-state colors.
 *
 * <p>Use with {@link dev.matswuuu.simulator.element.tree.DraggableContainer}:
 * {@code container.setLineRenderer(GraphLinkRenderer::render)} is not direct
 * because this renderer needs link state; instead build {@link Link} lists from
 * your tree model and call {@link #renderLinks(List, double, double)} inside a
 * {@code PreRenderEvent}, or map each container connection to a {@link Link}.
 */
public final class GraphLinkRenderer {

    private static final double SEGMENT_BASE = 3.0;

    private double animationOffset;

    /** Advances dash animation. Call every frame with {@code deltaSeconds}. */
    public void tick(double deltaSeconds) {
        if (deltaSeconds <= 0) {
            return;
        }
        animationOffset -= 0.02 * deltaSeconds;
        if (animationOffset <= 0) {
            animationOffset += 1.0;
        }
    }

    public double getAnimationOffset() {
        return animationOffset;
    }

    /**
     * Renders stroke pass first, then fill pass, mirroring wada's two loops.
     *
     * @param links link models with resolved colors
     * @param alpha global alpha multiplier (menu fade)
     * @param widthScale extra width added to the 3px segment base
     */
    public void renderLinks(List<Link> links, double alpha, double widthScale) {
        if (links == null || links.isEmpty()) {
            return;
        }
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableTexture2D();

        Tessellator tessellator = Enginex.getTessellator();
        BufferBuilder buffer = tessellator.getBufferBuilder();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
        for (Link link : links) {
            if (link == null || link.stroke == null) {
                continue;
            }
            emitStrip(buffer, link, link.stroke, alpha, widthScale + 1.5);
        }
        for (Link link : links) {
            if (link == null || link.fill == null) {
                continue;
            }
            emitStrip(buffer, link, link.fill, alpha, widthScale);
        }
        tessellator.draw();

        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.color(1, 1, 1, 1);
    }

    private void emitStrip(BufferBuilder buffer, Link link, Color color, double alpha, double width) {
        double startX = link.startX;
        double startY = link.startY;
        double vectorX = link.endX - startX;
        double vectorY = link.endY - startY;
        double length = Math.sqrt(vectorX * vectorX + vectorY * vectorY);
        if (length <= 0) {
            return;
        }
        double segment = SEGMENT_BASE + width;
        int count = (int) (length / Math.max(1.0, link.divisor <= 0 ? segment : link.divisor));
        if (count <= 0) {
            return;
        }
        double stepX = vectorX / count;
        double stepY = vectorY / count;
        double offset = link.animated ? animationOffset : 0.0;
        double half = segment / 2.0;

        color.alpha(alpha * link.alpha).apply();
        for (int i = 0; i < count; i++) {
            double x = startX + stepX * (i + offset);
            double y = startY + stepY * (i + offset);
            buffer.pos(x - half, y - half, 0).endVertex();
            buffer.pos(x + half, y - half, 0).endVertex();
            buffer.pos(x + half, y + half, 0).endVertex();
            buffer.pos(x - half, y + half, 0).endVertex();
        }
    }

    /**
     * Convenience adapter for {@code DraggableContainer.setLineRenderer}: draws a
     * single neutral link between two container elements.
     */
    public static void renderNeutral(AbstractElement<?> parent, AbstractElement<?> child, V3 start, V3 end) {
        GraphLinkRenderer renderer = new GraphLinkRenderer();
        Link link = new Link(start.getX(), start.getY(), end.getX(), end.getY());
        link.fill = new Color(0.5, 0.5, 0.5, 0.62);
        link.stroke = new Color(0.1, 0.1, 0.1, 0.62);
        renderer.renderLinks(java.util.Collections.singletonList(link), 1.0, 0.0);
    }

    /** Minimal link model with pre-resolved wada-style colors. */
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

        public static Link ofState(double startX, double startY, double endX, double endY,
                                   GraphNodeState state, GraphLinkColors colors,
                                   Color fallbackFill, Color fallbackStroke,
                                   double width, boolean animated) {
            Link link = new Link(startX, startY, endX, endY);
            link.divisor = width;
            link.animated = animated;
            if (colors != null) {
                link.fill = colors.fillFor(state, fallbackFill);
                link.stroke = colors.strokeFor(state, fallbackStroke);
            } else {
                link.fill = fallbackFill;
                link.stroke = fallbackStroke;
            }
            return link;
        }
    }
}
