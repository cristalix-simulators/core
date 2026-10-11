package dev.matswuuu.simulator.element.graph;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.math.V3;
import org.lwjgl.opengl.GL11;

import java.util.Collection;

/**
 * Dotted background grid in screen coordinates. Around every visible node it cuts a
 * stencil hole, so the grid never shows through a node.
 */
public class GraphGridRenderer {

    private static final double GRID_STEP = 50;
    private static final double DOT_SIZE = 4;
    private static final double DOT_ALPHA = 0.62;
    private static final double WAVE_SPEED = 0.01;
    private static final double WAVE_FALLOFF = 2.0;

    /** Radius of the hole in the grid around a node, in fractions of its size. */
    private static final double MASK_FACTOR = 0.85;

    private final GraphStyle style;
    private double wave;

    public GraphGridRenderer(GraphStyle style) {
        this.style = style;
    }

    public void advance(double partialTicks) {
        if (partialTicks <= 0) return;

        wave += WAVE_SPEED * partialTicks;
        if (wave > 1) wave -= 1;
    }

    public void render(V3 viewSize, V3 pos, double zoom, Collection<GraphNodeElement> nodes, double alpha) {
        if (!style.isDottedBackground()) return;

        double step = GRID_STEP;
        if (zoom <= 0) return;

        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableTexture2D();

        Tessellator tessellator = Enginex.getTessellator();
        BufferBuilder buffer = tessellator.getBufferBuilder();

        GlStateManager.pushMatrix();

        writeNodeMask(tessellator, buffer, viewSize, pos, zoom, nodes);
        drawDots(tessellator, buffer, viewSize, pos, step, alpha);

        GlStateManager.disableStencil();
        GlStateManager.popMatrix();

        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.color(1, 1, 1, 1);
    }

    /**
     * Cuts a hole in the grid around every visible node with the stencil buffer: the node
     * quads are written into the stencil with colour writes off, then the dots are only
     * rasterised where the stencil is not set, so the node sits in clean space.
     */
    private void writeNodeMask(Tessellator tessellator, BufferBuilder buffer, V3 viewSize,
                               V3 pos, double zoom, Collection<GraphNodeElement> nodes) {
        GlStateManager.enableStencil();
        GlStateManager.stencilMask(0xFF);
        GlStateManager.clearStencil(0);
        GlStateManager.clear(GL11.GL_STENCIL_BUFFER_BIT);

        GlStateManager.stencilFunc(GL11.GL_ALWAYS, 1, 0xFFFFFFFF);
        GlStateManager.stencilOp(GL11.GL_REPLACE, GL11.GL_REPLACE, GL11.GL_REPLACE);
        GlStateManager.colorMask(false, false, false, false);

        double centerX = viewSize.getX() / 2 + pos.getX();
        double centerY = viewSize.getY() / 2 + pos.getY();

        // Nothing visible means nothing to clear, and an empty draw is a wasted one.
        if (hasVisibleNode(nodes)) {
            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
            for (GraphNodeElement element : nodes) {
                if (!element.isVisibleOnScreen()) continue;

                // The element is placed at the node centre and sized to the node, so the
                // element itself carries the node box the mask has to clear.
                V3 nodePos = element.getPos();
                V3 nodeSize = element.getSize();

                double nodeX = centerX + nodePos.getX() * zoom;
                double nodeY = centerY + nodePos.getY() * zoom;
                double half = nodeSize.getX() * MASK_FACTOR * zoom;

                buffer.pos(nodeX - half, nodeY + half, 0).endVertex();
                buffer.pos(nodeX + half, nodeY + half, 0).endVertex();
                buffer.pos(nodeX + half, nodeY - half, 0).endVertex();
                buffer.pos(nodeX - half, nodeY - half, 0).endVertex();
            }
            tessellator.draw();
        }

        GlStateManager.colorMask(true, true, true, true);
        GlStateManager.stencilFunc(GL11.GL_NOTEQUAL, 1, 0xFFFFFFFF);
        GlStateManager.stencilOp(GL11.GL_KEEP, GL11.GL_KEEP, GL11.GL_KEEP);
        GlStateManager.stencilMask(0);
    }

    /** One draw per row: the wave gives every row its own {@code glPointSize}. */
    private void drawDots(Tessellator tessellator, BufferBuilder buffer, V3 viewSize,
                          V3 pos, double step, double alpha) {
        AbstractMenu.OVERLAY_BACKGROUND.apply(DOT_ALPHA * alpha);
        GlStateManager.translate(pos.getX() % step, pos.getY() % step, 0);

        double waveY = wave * viewSize.getY();
        double waveRange = step * 2;
        int columns = (int) (viewSize.getX() / step) + 1;
        int rows = (int) (viewSize.getY() / step) + 1;

        for (int row = -1; row <= rows; row++) {
            double dotY = row * step;

            double distance = Math.abs(waveY - dotY);
            double scale = WAVE_FALLOFF - Math.min(distance / waveRange, 1);
            GL11.glPointSize((float) (DOT_SIZE * scale));

            buffer.begin(GL11.GL_POINTS, DefaultVertexFormats.POSITION);
            for (int column = -1; column <= columns; column++) {
                buffer.pos(column * step, dotY, 0).endVertex();
            }
            tessellator.draw();
        }
    }

    private static boolean hasVisibleNode(Collection<GraphNodeElement> nodes) {
        for (GraphNodeElement element : nodes) {
            if (element.isVisibleOnScreen()) return true;
        }
        return false;
    }

}
