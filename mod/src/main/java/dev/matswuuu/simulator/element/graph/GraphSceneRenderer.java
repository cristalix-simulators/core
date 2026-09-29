package dev.matswuuu.simulator.element.graph;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.util.MathUtil;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The background scene image and the decor drifting on top of it. Owns the decor sprites, so a new style means a new renderer.
 *
 * <p>The background texture is resolved in the constructor and each decor sprite resolves
 * its own in its constructor, so nothing is resolved on the render path: a remote
 * ({@code http}) path registers itself and enqueues a download every time it is resolved,
 * and doing that once per texture per frame fills the client thread queue with downloads.
 * A style change replaces the whole renderer, so it re-resolves there.
 */
public class GraphSceneRenderer {

    private static final double BASE_SIZE = 64;
    private static final int DECOR_MAX_COUNT = 64;

    private final GraphStyle style;
    private final ResourceLocation background;
    private final Random random = new Random();
    private final List<GraphDecorSprite> decor = new ArrayList<>();

    public GraphSceneRenderer(GraphStyle style) {
        this.style = style;
        this.background = style.hasBackgroundTexture()
                ? SimulatorTexture.resolve(style.getBackgroundTexture())
                : null;
    }

    public void advance(double partialTicks, V3 viewSize) {
        if (!style.hasDecor()) return;

        ensureDecor(viewSize);
        for (GraphDecorSprite sprite : decor) {
            sprite.advance(partialTicks, viewSize);
        }
    }

    public void render(V3 viewSize, V3 canvasPos, double alpha) {
        Tessellator tessellator = Enginex.getTessellator();
        BufferBuilder buffer = tessellator.getBufferBuilder();

        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.enableTexture2D();

        drawBackground(tessellator, buffer, viewSize, canvasPos, alpha);
        drawDecor(tessellator, buffer, viewSize, alpha);

        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.disableBlend();
    }

    private void drawBackground(Tessellator tessellator, BufferBuilder buffer,
                                V3 viewSize, V3 canvasPos, double alpha) {
        if (background == null) return;

        Enginex.getClientApi().renderEngine().bindTexture(background);
        GlStateManager.color(1, 1, 1, (float) alpha);

        if (style.getBackgroundMode() == GraphBackgroundMode.TILE) {
            drawTiled(tessellator, buffer, viewSize, canvasPos);
        } else {
            drawStretched(tessellator, buffer, viewSize, canvasPos);
        }
    }

    /** Tile repeat: one quad over the whole screen while the texture coordinates travel past one. */
    private void drawTiled(Tessellator tessellator, BufferBuilder buffer, V3 viewSize, V3 canvasPos) {
        double tileWidth = style.getBackgroundWidth();
        double tileHeight = style.getBackgroundHeight();
        if (tileWidth <= 0 || tileHeight <= 0) return;

        // Without an explicit REPEAT the texture clamps at the edge.
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);

        double parallax = style.getBackgroundParallax();
        double startU = -canvasPos.getX() * parallax / tileWidth;
        double startV = -canvasPos.getY() * parallax / tileHeight;
        double endU = startU + viewSize.getX() / tileWidth;
        double endV = startV + viewSize.getY() / tileHeight;

        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(0, viewSize.getY(), 0).tex(startU, endV).endVertex();
        buffer.pos(viewSize.getX(), viewSize.getY(), 0).tex(endU, endV).endVertex();
        buffer.pos(viewSize.getX(), 0, 0).tex(endU, startV).endVertex();
        buffer.pos(0, 0, 0).tex(startU, startV).endVertex();
        tessellator.draw();
    }

    private void drawStretched(Tessellator tessellator, BufferBuilder buffer, V3 viewSize, V3 canvasPos) {
        double sourceWidth = style.getBackgroundWidth();
        double sourceHeight = style.getBackgroundHeight();

        double scaleX = viewSize.getX() / sourceWidth;
        double scaleY = viewSize.getY() / sourceHeight;

        double scale;
        switch (style.getBackgroundMode()) {
            case NONE:
                scale = 1;
                break;
            case FILL_WIDTH:
                scale = scaleX;
                break;
            case FILL_HEIGHT:
                scale = scaleY;
                break;
            default:
                // FILL means cover: take the larger side, the edges go off screen.
                scale = Math.max(scaleX, scaleY);
                break;
        }

        double width = sourceWidth * scale;
        double height = sourceHeight * scale;

        double slackX = Math.max((width - viewSize.getX()) / 2, 0);
        double slackY = Math.max((height - viewSize.getY()) / 2, 0);

        double parallax = style.getBackgroundParallax();
        double left = (viewSize.getX() - width) / 2 + MathUtil.clamp(canvasPos.getX() * parallax, -slackX, slackX);
        double top = (viewSize.getY() - height) / 2 + MathUtil.clamp(canvasPos.getY() * parallax, -slackY, slackY);

        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(left, top + height, 0).tex(0, 1).endVertex();
        buffer.pos(left + width, top + height, 0).tex(1, 1).endVertex();
        buffer.pos(left + width, top, 0).tex(1, 0).endVertex();
        buffer.pos(left, top, 0).tex(0, 0).endVertex();
        tessellator.draw();
    }

    private void drawDecor(Tessellator tessellator, BufferBuilder buffer, V3 viewSize, double alpha) {
        if (!style.hasDecor()) return;

        int frames = style.getDecorFrames();
        double frameStep = 1.0 / frames;

        for (GraphDecorSprite sprite : decor) {
            double brightness = sprite.fadedBrightness(viewSize);
            if (brightness <= 0) continue;

            ResourceLocation location = sprite.getLocation();
            if (location == null) continue;

            double size = BASE_SIZE * sprite.getScale();
            double left = sprite.getPosX();
            double top = sprite.getPosY();

            double u0 = sprite.getFrame() * frameStep;
            double u1 = u0 + frameStep;

            Enginex.getClientApi().renderEngine().bindTexture(location);
            GlStateManager.color((float) brightness, (float) brightness, (float) brightness, (float) alpha);

            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
            buffer.pos(left, top + size, 0).tex(u0, 1).endVertex();
            buffer.pos(left + size, top + size, 0).tex(u1, 1).endVertex();
            buffer.pos(left + size, top, 0).tex(u1, 0).endVertex();
            buffer.pos(left, top, 0).tex(u0, 0).endVertex();
            tessellator.draw();
        }
    }

    private void ensureDecor(V3 viewSize) {
        List<String> textures = style.getDecorTextures();
        // hasDecor() already keeps the empty list out of advance(), but the cycle below
        // would divide by zero, so the guard is repeated where it is needed.
        if (textures == null || textures.isEmpty()) return;

        int target = Math.min(style.getDecorCount(), DECOR_MAX_COUNT);

        while (decor.size() < target) {
            String texture = textures.get(decor.size() % textures.size());
            decor.add(new GraphDecorSprite(texture, random, viewSize, style.getDecorFrames()));
        }
        while (decor.size() > target) {
            decor.remove(decor.size() - 1);
        }
    }

}
