package dev.matswuuu.simulator.element.graph;

import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.math.V3;
import org.lwjgl.opengl.GL11;

import java.util.List;

/**
 * Draws every link of one graph in a single batch, as a dotted line. A link grows out of
 * its parent towards its child: a progress of {@code 0} is a single point on the parent
 * and draws nothing, {@code 1} spans the whole parent to child segment. The dot spacing
 * and whether the dots crawl are decided per link by {@link GraphLink}, not here.
 *
 * <p>The ported renderer took the style in its constructor and never read it, so the
 * implicit constructor is the whole constructor: every value drawn here comes off the
 * link.
 */
public class GraphLinkRenderer {

    private static final double DOT_SIZE = 3;
    private static final double STROKE_SIZE = 1.5;
    private static final double ANIMATION_SPEED = 0.02;

    /** How far the crawling dots of a link have travelled, in dots. */
    private double offset;

    public void advance(double partialTicks) {
        // Without the guard a zero delta still wraps the offset into the next period
        // instead of leaving it where it is.
        if (partialTicks <= 0) return;

        offset -= ANIMATION_SPEED * partialTicks;
        if (offset <= 0) offset += 1;
    }

    public void render(List<GraphLink> links, double alpha) {
        if (links.isEmpty()) return;

        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableTexture2D();

        Tessellator tessellator = Enginex.getTessellator();
        BufferBuilder buffer = tessellator.getBufferBuilder();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);

        // Strokes before the fill, otherwise they would cover it.
        for (GraphLink link : links) {
            if (!link.isVisible() || link.getStrokeColor() == null) continue;
            append(buffer, link, alpha, link.getStrokeColor(), STROKE_SIZE);
        }

        for (GraphLink link : links) {
            if (!link.isVisible()) continue;
            append(buffer, link, alpha, link.getColor(), 0);
        }

        tessellator.draw();

        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.color(1, 1, 1, 1);
    }

    /**
     * Appends one link as its run of dots, from the parent end towards the child end: a
     * link below full progress is drawn shorter, with the child end still sliding back
     * onto the parent, so it grows out of the parent towards the child and a progress of
     * {@code 0} collapses onto the parent and draws nothing.
     *
     * @param bulge extra size added to the dot size, for the stroke
     */
    private void append(BufferBuilder buffer, GraphLink link, double alpha, Color color, double bulge) {
        // A node element is placed at its node centre, so its position is the endpoint. The
        // endpoints are carried as plain doubles from here on: V3 is immutable, so lerping
        // the growing end through one would allocate once per link per pass, twice per
        // link per frame once a stroke is set.
        V3 parentPos = link.getParent().getPos();
        V3 childPos = link.getChild().getPos();

        double toX = parentPos.getX();
        double toY = parentPos.getY();

        double progress = Math.max(0, Math.min(1, link.getProgress()));
        double fromX = toX + (childPos.getX() - toX) * progress;
        double fromY = toY + (childPos.getY() - toY) * progress;

        double deltaX = toX - fromX;
        double deltaY = toY - fromY;
        double length = Math.sqrt(deltaX * deltaX + deltaY * deltaY);
        if (length <= 0) return;

        int count = (int) (length / dotStep(link.getDotStep()));
        if (count <= 0) return;

        double stepX = deltaX / count;
        double stepY = deltaY / count;
        double shift = link.isAnimated() ? offset : 0;

        int red = color.getIntR();
        int green = color.getIntG();
        int blue = color.getIntB();
        int colorAlpha = (int) (color.getIntAlpha() * alpha);
        double size = DOT_SIZE + bulge;

        for (int index = 0; index < count; index++) {
            double x = fromX + stepX * (index + shift);
            double y = fromY + stepY * (index + shift);

            buffer.pos(x - size, y + size, 0).color(red, green, blue, colorAlpha).endVertex();
            buffer.pos(x + size, y + size, 0).color(red, green, blue, colorAlpha).endVertex();
            buffer.pos(x + size, y - size, 0).color(red, green, blue, colorAlpha).endVertex();
            buffer.pos(x - size, y - size, 0).color(red, green, blue, colorAlpha).endVertex();
        }
    }

    /**
     * The step comes from a public field, and a {@code 0} makes the dot count
     * {@code Integer.MAX_VALUE}, which is a two billion vertex loop. A non-positive or
     * non-finite step draws one dot per unit of length.
     */
    private static double dotStep(double step) {
        return step <= 0 || !Double.isFinite(step) ? 1 : step;
    }

}
