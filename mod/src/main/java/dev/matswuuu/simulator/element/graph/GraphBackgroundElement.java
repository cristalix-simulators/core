package dev.matswuuu.simulator.element.graph;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.event.tick.PostRenderEvent;
import gg.cristalix.enginex.math.V3;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * The graph background as a single child element: the scene image with its drifting
 * decor, the dotted grid and the halos behind the taken nodes. A halo is a radial
 * falloff that reaches transparent at its rim rather than a filled box, which is what
 * makes it read as a glow instead of a plate lying on the background.
 *
 * <p>The element box is the viewport. Everything is drawn in local coordinates, so a
 * caller only has to place and size it; the graph pan and zoom arrive through
 * {@link #setCamera(V3, double)} and the nodes themselves through
 * {@link #setNodes(Collection)}.
 *
 * <p>The scene is drawn in {@link #render(double, double, double)}, the halos and the
 * grid in a {@link PostRenderEvent} handler, so the grid ends up on top of the scene
 * instead of under it. Both runs happen inside this element's own transform, so the whole
 * background is faded along with the element. It is not clipped: {@link Container} sets no
 * scissor and no stencil, and {@link GraphBackgroundMode#FILL} is meant to overflow the
 * box so the image covers the viewport edge to edge. Only a parent that masks its
 * children clips this.
 */
public class GraphBackgroundElement extends Container {

    /**
     * Half extent of the halo behind a taken node, in fractions of its size.
     *
     * <p>Narrower than the node looks like it should be: the falloff has to finish inside the frame
     * the node already draws, or the glow becomes a second edge to read instead of a light behind
     * one. The figure this replaced was tuned against a hard-edged quad, where the full width was
     * the point.
     */
    private static final double HALO_SCALE = 0.62;
    /**
     * Strength at the centre of the halo, and zero at its rim.
     *
     * <p>Low, because the centre sits over the node's own art: a falloff strong enough to read on
     * its own would wash the frame and the icon it is meant to sit behind.
     */
    private static final double HALO_BASE_ALPHA = 0.34;

    /**
     * Segments one halo is built from. Enough that the rim does not read as a polygon at the top of
     * the zoom range, where the rim is at its largest on screen and any faceting is at its most
     * visible. Two more than a circle strictly needs, since the vertices land on the axes.
     */
    private static final int HALO_SEGMENTS = 32;

    private final List<GraphNodeElement> nodes = new ArrayList<>();

    private GraphStyle style = new GraphStyle();
    private GraphSceneRenderer scene = new GraphSceneRenderer(style);
    private GraphGridRenderer grid = new GraphGridRenderer(style);

    private V3 cameraOffset = new V3();
    private double zoom = 1.0;

    public GraphBackgroundElement() {
        // The scene is drawn in render(), the grid in this handler, so the grid has to
        // run after render() to stay on top of it.
        registerEvent(PostRenderEvent.class, event -> renderOverlay());
    }

    /**
     * Swaps in another style. The renderers are rebuilt, so the decor sprites are dropped
     * and the grid wave starts over.
     */
    public GraphBackgroundElement setStyle(GraphStyle style) {
        this.style = style == null ? new GraphStyle() : style;
        this.scene = new GraphSceneRenderer(this.style);
        this.grid = new GraphGridRenderer(this.style);
        return this;
    }

    /**
     * The nodes the halos and the grid mask are derived from. The collection is copied:
     * a caller mutating its own list (a branch opening or closing) must not change what
     * the background draws halfway through a frame, so it hands the list over again
     * instead. {@code null} clears it.
     */
    public GraphBackgroundElement setNodes(Collection<GraphNodeElement> nodes) {
        this.nodes.clear();
        if (nodes != null) {
            this.nodes.addAll(nodes);
        }
        return this;
    }

    /**
     * @param offset graph pan in viewport pixels, {@code null} for none
     * @param zoom   graph zoom, a value of 0 or less is read as 1
     */
    public void setCamera(V3 offset, double zoom) {
        this.cameraOffset = offset == null ? new V3() : offset;
        this.zoom = zoom <= 0 ? 1.0 : zoom;
    }

    /** Advances the decor and the grid wave. Call once per tick. */
    public void tick(double deltaSeconds) {
        if (deltaSeconds <= 0) {
            return;
        }
        scene.advance(deltaSeconds, getSize());
        grid.advance(deltaSeconds);
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {
        V3 size = getSize();
        if (size == null) {
            return;
        }
        double alpha = getAbsoluteAlpha();
        if (size.getX() <= 0 || size.getY() <= 0 || alpha <= 0) {
            return;
        }
        scene.render(size, cameraOffset, alpha);
    }

    /**
     * Halos and the dotted grid stay on the raw untextured path, which this client
     * honours, and run after the scene so they are not covered by it.
     *
     * <p>The halos are not tied to the dotted background: they are the progress cue of a
     * taken node, and switching the grid off must not take them with it.
     */
    private void renderOverlay() {
        V3 size = getSize();
        if (size == null) {
            return;
        }
        double alpha = getAbsoluteAlpha();
        if (size.getX() <= 0 || size.getY() <= 0 || alpha <= 0) {
            return;
        }
        renderHalos(size, alpha);
        // The grid culls per node on its own, so it gets the whole list.
        grid.render(size, cameraOffset, zoom, nodes, alpha);
    }

    private void renderHalos(V3 size, double alpha) {
        if (!hasTakenNode()) {
            return;
        }

        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableTexture2D();

        Color halo = AbstractMenu.OVERLAY_BACKGROUND;
        int red = halo.getIntR();
        int green = halo.getIntG();
        int blue = halo.getIntB();
        int centerAlpha = (int) (halo.getIntAlpha() * HALO_BASE_ALPHA * alpha);

        Tessellator tessellator = Enginex.getTessellator();
        BufferBuilder buffer = tessellator.getBufferBuilder();
        // Independent triangles, not a fan: a fan would treat its first vertex as a shared
        // centre and every later one as a new edge, so two nodes' fans in one buffer would
        // draw triangles spanning the gap between them.
        buffer.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_COLOR);

        double centerX = size.getX() / 2 + cameraOffset.getX();
        double centerY = size.getY() / 2 + cameraOffset.getY();
        for (GraphNodeElement node : nodes) {
            if (!node.getState().isTaken()) continue;

            V3 nodePos = node.getPos();
            V3 nodeSize = node.getSize();

            double x = centerX + nodePos.getX() * zoom;
            double y = centerY + nodePos.getY() * zoom;
            double half = nodeSize.getX() * HALO_SCALE * zoom;

            // Centre at full strength, rim at zero: the falloff is what makes this a halo. One
            // flat quad at one alpha reads as a rectangle lying on the background instead.
            for (int segment = 0; segment < HALO_SEGMENTS; segment++) {
                double from = 2 * Math.PI * segment / HALO_SEGMENTS;
                double to = 2 * Math.PI * (segment + 1) / HALO_SEGMENTS;

                buffer.pos(x, y, 0).color(red, green, blue, centerAlpha).endVertex();
                buffer.pos(x + Math.cos(from) * half, y + Math.sin(from) * half, 0)
                        .color(red, green, blue, 0).endVertex();
                buffer.pos(x + Math.cos(to) * half, y + Math.sin(to) * half, 0)
                        .color(red, green, blue, 0).endVertex();
            }
        }
        tessellator.draw();

        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.color(1, 1, 1, 1);
    }

    /** A graph with nothing taken has nothing to halo, and an empty draw would be wasted. */
    private boolean hasTakenNode() {
        for (GraphNodeElement node : nodes) {
            if (node.getState().isTaken()) return true;
        }
        return false;
    }

}
