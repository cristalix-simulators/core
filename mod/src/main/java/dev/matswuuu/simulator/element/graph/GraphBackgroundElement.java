package dev.matswuuu.simulator.element.graph;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.util.MathUtil;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Graph scene background extracted from {@code wada-mod.jar}.
 *
 * <p>Covers three wada renderers in one element, drawn in wada's order
 * (scene first, then halos, then grid):
 * <ul>
 * <li>scene texture with parallax and {@link GraphBackgroundMode}
 * ({@code h.c.d}: TILE repeat vs FILL cover, {@code backgroundParallax} 0.25,
 * source size 1920x1080);</li>
 * <li>dotted grid ({@code h.c.a}): 50px spacing drawn as GL points whose size
 * follows a highlight band traveling down the screen ({@code 0.01/sec}
 * phase), grey {@code 0.62} alpha;</li>
 * <li>drifting decor sprites ({@code h.c.d} + {@code h.c.b}):
 * {@code decorCount} 18 items, {@code decorFrames} horizontal sprite-sheet
 * frames, ~64px base size, diagonal drift with off-screen respawn;</li>
 * <li>node halo squares ({@code h.c.a}): squares around taken nodes with
 * half-extent {@code nodeSize * 0.85}, positioned and scaled by the graph
 * zoom.</li>
 * </ul>
 *
 * <p>Node coordinates supplied to {@link #setHalos(List)} are graph-space
 * centers; the element applies the pan offset and zoom the same way the node
 * container does, so halos stay glued to their nodes at any scale.
 */
public class GraphBackgroundElement extends Container {

    private static final double GRID_SPACING = 50.0;
    private static final double GRID_POINT_SIZE = 4.0;
    private static final double GRID_BASE_ALPHA = 0.62;
    private static final double GRID_PHASE_SPEED = 0.01;
    private static final double GRID_PHASE_FALLOFF = 2.0;
    private static final double HALO_SCALE = 0.85;
    private static final double HALO_BASE_ALPHA = 0.5;
    private static final double DECOR_BASE_SIZE = 64.0;
    private static final double DECOR_MAX_SPEED = 0.35;
    private static final double DECOR_MAX_ALPHA = 0.5;
    private static final double DECOR_RESPAWN_MARGIN = 400.0;
    private static final double DEFAULT_PARALLAX = 0.25;
    private static final int DEFAULT_SOURCE_WIDTH = 1920;
    private static final int DEFAULT_SOURCE_HEIGHT = 1080;
    private static final int DEFAULT_DECOR_COUNT = 18;
    private static final int MAX_DECOR_COUNT = 64;
    private static final int DECOR_FRAME_SEED_COUNT = 4;

    private final List<String> decorTextures = new ArrayList<>();
    private final List<DecorSprite> decorSprites = new ArrayList<>();
    private final List<NodeHalo> halos = new ArrayList<>();
    private final Random random = new Random();

    private V3 treeOffset = new V3();
    private double zoom = 1.0;
    private double gridPhase;

    private ResourceLocation backgroundLocation;
    private double backgroundParallax = DEFAULT_PARALLAX;
    private GraphBackgroundMode backgroundMode = GraphBackgroundMode.FILL;
    private int backgroundWidth = DEFAULT_SOURCE_WIDTH;
    private int backgroundHeight = DEFAULT_SOURCE_HEIGHT;

    private int decorCount = DEFAULT_DECOR_COUNT;
    private int decorFrames = 1;

    private boolean dottedBackground = true;

    public GraphBackgroundElement setBackgroundTexture(String texture) {
        this.backgroundLocation = SimulatorTexture.resolve(texture);
        return this;
    }

    public GraphBackgroundElement setBackgroundParallax(double parallax) {
        this.backgroundParallax = parallax;
        return this;
    }

    public GraphBackgroundElement setBackgroundMode(GraphBackgroundMode mode) {
        this.backgroundMode = mode == null ? GraphBackgroundMode.FILL : mode;
        return this;
    }

    public GraphBackgroundElement setBackgroundSourceSize(int width, int height) {
        this.backgroundWidth = Math.max(1, width);
        this.backgroundHeight = Math.max(1, height);
        return this;
    }

    public GraphBackgroundElement setDecorTextures(List<Display> displays) {
        decorTextures.clear();
        decorSprites.clear();
        if (displays != null) {
            for (Display display : displays) {
                if (!(display instanceof TextureDisplay)) {
                    continue;
                }
                String path = ((TextureDisplay) display).getPath();
                if (path == null || path.isEmpty()) {
                    continue;
                }
                decorTextures.add(path);
            }
        }
        return this;
    }

    public GraphBackgroundElement setDecorCount(int decorCount) {
        this.decorCount = Math.max(0, decorCount);
        return this;
    }

    public GraphBackgroundElement setDecorFrames(int decorFrames) {
        this.decorFrames = Math.max(1, decorFrames);
        return this;
    }

    public GraphBackgroundElement setDottedBackground(boolean dottedBackground) {
        this.dottedBackground = dottedBackground;
        return this;
    }

    public GraphBackgroundElement setTreeOffset(V3 treeOffset) {
        this.treeOffset = treeOffset == null ? new V3() : treeOffset;
        return this;
    }

    public GraphBackgroundElement setZoom(double zoom) {
        this.zoom = zoom <= 0 ? 1.0 : zoom;
        return this;
    }

    public GraphBackgroundElement setHalos(List<NodeHalo> halos) {
        this.halos.clear();
        if (halos != null) {
            this.halos.addAll(halos);
        }
        return this;
    }

    public GraphBackgroundElement addHalo(double x, double y, double nodeSize) {
        this.halos.add(new NodeHalo(x, y, nodeSize));
        return this;
    }

    public GraphBackgroundElement clearHalos() {
        this.halos.clear();
        return this;
    }

    /**
     * Advances decor drift and the dotted grid highlight band.
     * Call every frame with {@code deltaSeconds}.
     */
    public void tick(double deltaSeconds) {
        if (deltaSeconds <= 0) {
            return;
        }
        gridPhase += GRID_PHASE_SPEED * deltaSeconds;
        if (gridPhase > 1.0) {
            gridPhase -= 1.0;
        }
        V3 size = getSize();
        double screenW = size == null ? 0.0 : size.getX();
        double screenH = size == null ? 0.0 : size.getY();
        refreshDecor(screenW, screenH);
        for (DecorSprite sprite : decorSprites) {
            sprite.tick(deltaSeconds, screenW, screenH, decorFrames);
        }
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {
        V3 size = getSize();
        if (size == null) {
            return;
        }
        double screenW = size.getX();
        double screenH = size.getY();
        double alpha = getAbsoluteAlpha();
        if (screenW <= 0 || screenH <= 0 || alpha <= 0) {
            return;
        }
        renderScene(screenW, screenH, alpha);
        if (dottedBackground) {
            renderHalos(screenW, screenH, alpha);
            renderDottedGrid(screenW, screenH, alpha);
        }
    }

    private void renderScene(double screenW, double screenH, double alpha) {
        boolean drawn = false;
        if (backgroundLocation != null) {
            drawn = true;
            boolean tile = backgroundMode == GraphBackgroundMode.TILE;
            beginTextured();
            bindTexture(backgroundLocation, tile);
            GlStateManager.color(1.0f, 1.0f, 1.0f, (float) alpha);
            if (tile) {
                renderTiledBackground(screenW, screenH);
            } else {
                renderFittedBackground(screenW, screenH);
            }
        }
        if (!decorSprites.isEmpty()) {
            if (!drawn) {
                beginTextured();
            }
            drawn = true;
            renderDecor(screenW, alpha);
        }
        if (drawn) {
            restore();
        }
    }

    private void renderTiledBackground(double screenW, double screenH) {
        double sourceW = backgroundWidth;
        double sourceH = backgroundHeight;
        if (sourceW <= 0 || sourceH <= 0) {
            return;
        }
        double u0 = -treeOffset.getX() * backgroundParallax / sourceW;
        double v0 = -treeOffset.getY() * backgroundParallax / sourceH;
        double u1 = u0 + screenW / sourceW;
        double v1 = v0 + screenH / sourceH;
        drawTexturedQuad(0.0, 0.0, screenW, screenH, u0, v0, u1, v1);
    }

    private void renderFittedBackground(double screenW, double screenH) {
        double sourceW = backgroundWidth;
        double sourceH = backgroundHeight;
        if (sourceW <= 0 || sourceH <= 0) {
            return;
        }
        double widthScale = screenW / sourceW;
        double heightScale = screenH / sourceH;
        double scale;
        switch (backgroundMode) {
            case NONE:
                scale = 1.0;
                break;
            case FILL_WIDTH:
                scale = widthScale;
                break;
            case FILL_HEIGHT:
                scale = heightScale;
                break;
            default:
                scale = Math.max(widthScale, heightScale);
                break;
        }
        double imageW = sourceW * scale;
        double imageH = sourceH * scale;
        double overflowX = Math.max((imageW - screenW) / 2.0, 0.0);
        double overflowY = Math.max((imageH - screenH) / 2.0, 0.0);
        double x = (screenW - imageW) / 2.0
                + MathUtil.clamp(treeOffset.getX() * backgroundParallax, -overflowX, overflowX);
        double y = (screenH - imageH) / 2.0
                + MathUtil.clamp(treeOffset.getY() * backgroundParallax, -overflowY, overflowY);
        drawTexturedQuad(x, y, imageW, imageH, 0.0, 0.0, 1.0, 1.0);
    }

    private void renderDecor(double screenW, double alpha) {
        double frameWidth = 1.0 / decorFrames;
        for (DecorSprite sprite : decorSprites) {
            double fade = sprite.alpha(screenW);
            if (fade <= 0.0) {
                continue;
            }
            double size = DECOR_BASE_SIZE * sprite.scale;
            double u0 = sprite.frame * frameWidth;
            bindTexture(sprite.texture, true);
            GlStateManager.color((float) fade, (float) fade, (float) fade, (float) alpha);
            drawTexturedQuad(sprite.x, sprite.y, size, size, u0, 0.0, u0 + frameWidth, 1.0);
        }
    }

    private void renderHalos(double screenW, double screenH, double alpha) {
        if (halos.isEmpty()) {
            return;
        }
        beginUntextured();
        Palette.GREY_MIDDLE.alpha(HALO_BASE_ALPHA * alpha).apply();

        Tessellator tessellator = Enginex.getTessellator();
        BufferBuilder buffer = tessellator.getBufferBuilder();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
        double centerX = screenW / 2.0 + treeOffset.getX();
        double centerY = screenH / 2.0 + treeOffset.getY();
        for (NodeHalo halo : halos) {
            double x = centerX + halo.x * zoom;
            double y = centerY + halo.y * zoom;
            double half = halo.nodeSize * HALO_SCALE * zoom;
            buffer.pos(x - half, y + half, 0.0).endVertex();
            buffer.pos(x + half, y + half, 0.0).endVertex();
            buffer.pos(x + half, y - half, 0.0).endVertex();
            buffer.pos(x - half, y - half, 0.0).endVertex();
        }
        tessellator.draw();
        restore();
    }

    private void renderDottedGrid(double screenW, double screenH, double alpha) {
        if (zoom <= 0) {
            return;
        }
        beginUntextured();
        Palette.GREY_MIDDLE.alpha(GRID_BASE_ALPHA * alpha).apply();

        Tessellator tessellator = Enginex.getTessellator();
        BufferBuilder buffer = tessellator.getBufferBuilder();
        double phaseY = gridPhase * screenH;
        double falloff = GRID_SPACING * GRID_PHASE_FALLOFF;
        int columns = (int) (screenW / GRID_SPACING) + 1;
        int rows = (int) (screenH / GRID_SPACING) + 1;

        GlStateManager.pushMatrix();
        GlStateManager.translate(treeOffset.getX() % GRID_SPACING, treeOffset.getY() % GRID_SPACING, 0.0);
        for (int row = -1; row <= rows; row++) {
            double y = row * GRID_SPACING;
            double fade = GRID_PHASE_FALLOFF - Math.min(Math.abs(phaseY - y) / falloff, 1.0);
            GlStateManager.pointSize((float) (GRID_POINT_SIZE * fade));
            buffer.begin(GL11.GL_POINTS, DefaultVertexFormats.POSITION);
            for (int column = -1; column <= columns; column++) {
                buffer.pos(column * GRID_SPACING, y, 0.0).endVertex();
            }
            tessellator.draw();
        }
        GlStateManager.popMatrix();
        restore();
    }

    private void refreshDecor(double screenW, double screenH) {
        if (decorTextures.isEmpty() || decorCount <= 0) {
            decorSprites.clear();
            return;
        }
        int target = Math.min(decorCount, MAX_DECOR_COUNT);
        while (decorSprites.size() < target) {
            String texture = decorTextures.get(decorSprites.size() % decorTextures.size());
            decorSprites.add(new DecorSprite(SimulatorTexture.resolve(texture), random, screenW, screenH, true));
        }
        while (decorSprites.size() > target) {
            decorSprites.remove(decorSprites.size() - 1);
        }
    }

    private static void beginUntextured() {
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableTexture2D();
    }

    private static void beginTextured() {
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.enableTexture2D();
    }

    private static void bindTexture(ResourceLocation location, boolean repeat) {
        if (location == null) {
            return;
        }
        Enginex.getClientApi().renderEngine().bindTexture(location);
        if (repeat) {
            GlStateManager.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
            GlStateManager.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        }
    }

    private static void drawTexturedQuad(double x, double y, double width, double height,
                                         double u0, double v0, double u1, double v1) {
        Tessellator tessellator = Enginex.getTessellator();
        BufferBuilder buffer = tessellator.getBufferBuilder();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(x, y, 0.0).tex(u0, v1).endVertex();
        buffer.pos(x + width, y, 0.0).tex(u1, v1).endVertex();
        buffer.pos(x + width, y + height, 0.0).tex(u1, v0).endVertex();
        buffer.pos(x, y + height, 0.0).tex(u0, v0).endVertex();
        tessellator.draw();
    }

    private static void restore() {
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
    }

    /**
     * Hallo marker for a taken graph node, in graph space: {@code x}/{@code y} is the
     * node center and {@code nodeSize} its width.
     */
    public static class NodeHalo {

        public final double x;
        public final double y;
        public final double nodeSize;

        public NodeHalo(double x, double y, double nodeSize) {
            this.x = x;
            this.y = y;
            this.nodeSize = nodeSize;
        }

    }

    private static class DecorSprite {

        private final ResourceLocation texture;
        private final Random random;

        private double x;
        private double y;
        private double scale;
        private double speed;
        private double baseAlpha;
        private int frame;
        private double frameElapsed;
        private double frameDuration;

        private DecorSprite(ResourceLocation texture, Random random, double screenW, double screenH, boolean initial) {
            this.texture = texture;
            this.random = random;
            respawn(screenW, screenH, initial);
        }

        private void tick(double deltaSeconds, double screenW, double screenH, int frames) {
            x -= speed * deltaSeconds;
            y += speed * deltaSeconds;
            if (frames > 1) {
                frameElapsed += deltaSeconds;
                if (frameElapsed >= frameDuration) {
                    frameElapsed = 0.0;
                    frame = (frame + 1) % frames;
                }
            }
            double size = DECOR_BASE_SIZE * scale;
            if (x + size < -DECOR_RESPAWN_MARGIN || y - size > screenH + DECOR_RESPAWN_MARGIN) {
                respawn(screenW, screenH, false);
            }
        }

        private void respawn(double screenW, double screenH, boolean initial) {
            scale = 0.4 + random.nextDouble() * 3.1;
            speed = Math.min(DECOR_MAX_SPEED, random.nextDouble() * DECOR_MAX_SPEED * 2.0 / scale);
            baseAlpha = Math.min(DECOR_MAX_ALPHA, 0.1 + random.nextDouble());
            frame = random.nextInt(Math.max(DECOR_FRAME_SEED_COUNT, 1));
            frameDuration = 4.0 + random.nextDouble() * 4.0;
            frameElapsed = 0.0;
            double size = DECOR_BASE_SIZE * scale;
            x = random.nextDouble() * screenW;
            y = initial ? random.nextDouble() * screenH : -size - random.nextDouble() * DECOR_RESPAWN_MARGIN;
        }

        /**
         * Base alpha faded out towards the left and right screen edges only, so
         * sprites keep their full strength while falling through the middle.
         */
        private double alpha(double screenW) {
            double half = screenW / 2.0;
            if (half <= 0.0) {
                return baseAlpha;
            }
            double centerX = x + DECOR_BASE_SIZE * scale / 2.0;
            double edge = Math.min(centerX, screenW - centerX);
            return Math.max(baseAlpha * (edge / half), 0.0);
        }

    }

}
