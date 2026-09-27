package dev.matswuuu.simulator.element.graph;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.event.tick.PostRenderEvent;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.util.MathUtil;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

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

    private final Image sceneImage = new Image();
    private final List<String> decorTextures = new ArrayList<>();
    private final List<DecorSprite> decorSprites = new ArrayList<>();
    private final List<NodeHalo> halos = new ArrayList<>();
    private final Random random = new Random();

    private V3 treeOffset = new V3();
    private double zoom = 1.0;
    private double gridPhase;

    private double backgroundParallax = DEFAULT_PARALLAX;
    private GraphBackgroundMode backgroundMode = GraphBackgroundMode.FILL;
    private int backgroundWidth = DEFAULT_SOURCE_WIDTH;
    private int backgroundHeight = DEFAULT_SOURCE_HEIGHT;

    private int decorCount = DEFAULT_DECOR_COUNT;
    private int decorFrames = 1;

    private boolean dottedBackground = true;

    public GraphBackgroundElement() {
        addChild(sceneImage);
        // The scene and the decor are children, so the raw overlay has to run after
        // them to stay on top; PostRenderEvent fires inside this element's transform.
        registerEvent(PostRenderEvent.class, event -> renderOverlay());
    }

    /**
     * Binds the raw path as the texture location and lets the engine resolve it,
     * instead of pre-downloading it under a {@code storage:} prefix. The talent menu
     * binds the same way, and it is the only variant that loads.
     */
    public GraphBackgroundElement setBackgroundTexture(String texture) {
        SimulatorTexture.loadRemote(texture, loaded -> {
            sceneImage.setEnabled(loaded != null);
            sceneImage.setTexture(loaded);
        });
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
        clearDecorSprites();
        decorTextures.clear();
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
        double screenW = size.getX();
        double screenH = size.getY();
        double alpha = getAbsoluteAlpha();
        if (screenW <= 0 || screenH <= 0 || alpha <= 0) {
            return;
        }

        layoutScene(screenW, screenH);
        for (DecorSprite sprite : decorSprites) {
            sprite.layout(screenW, decorFrames);
        }
    }

    /**
     * The scene is an {@link Image} placed over this element's box, so the fitted and
     * tiled modes collapse into element geometry: the fitted modes scale the source to
     * cover the box and centre it, the tiled mode keeps the box and scrolls the UV
     * window with the parallax offset.
     */
    private void layoutScene(double screenW, double screenH) {
        if (backgroundWidth <= 0 || backgroundHeight <= 0) {
            return;
        }
        if (backgroundMode == GraphBackgroundMode.TILE) {
            double u0 = -treeOffset.getX() * backgroundParallax / backgroundWidth;
            double v0 = -treeOffset.getY() * backgroundParallax / backgroundHeight;
            sceneImage
                    .setRepeat(true)
                    .setMinUV(new V3(u0, v0))
                    .setMaxUV(new V3(u0 + screenW / backgroundWidth, v0 + screenH / backgroundHeight))
                    .setPos(0.0, 0.0, 0.0)
                    .setSize(screenW, screenH, 0.0);
            return;
        }
        double widthScale = screenW / backgroundWidth;
        double heightScale = screenH / backgroundHeight;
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
        double imageW = backgroundWidth * scale;
        double imageH = backgroundHeight * scale;
        double overflowX = Math.max((imageW - screenW) / 2.0, 0.0);
        double overflowY = Math.max((imageH - screenH) / 2.0, 0.0);
        double x = (screenW - imageW) / 2.0
                + MathUtil.clamp(treeOffset.getX() * backgroundParallax, -overflowX, overflowX);
        double y = (screenH - imageH) / 2.0
                + MathUtil.clamp(treeOffset.getY() * backgroundParallax, -overflowY, overflowY);
        sceneImage
                .setRepeat(false)
                .setMinUV(new V3())
                .setMaxUV(new V3(1.0, 1.0))
                .setPos(x, y, 0.0)
                .setSize(imageW, imageH, 0.0);
    }

    /**
     * Halos and the dotted grid stay on the raw untextured path, which this client
     * honours, and run after the inline scene and decor so they are not covered.
     */
    private void renderOverlay() {
        if (!dottedBackground) {
            return;
        }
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
        renderHalos(screenW, screenH, alpha);
        renderDottedGrid(screenW, screenH, alpha);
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

    /**
     * Drops every sprite together with its child image. Clearing the list alone leaves
     * the images parented here, so a reopened menu stacks another set on top.
     */
    private void clearDecorSprites() {
        for (DecorSprite sprite : decorSprites) {
            removeChild(sprite.image);
        }
        decorSprites.clear();
    }

    private void refreshDecor(double screenW, double screenH) {
        if (decorTextures.isEmpty() || decorCount <= 0) {
            clearDecorSprites();
            return;
        }
        int target = Math.min(decorCount, MAX_DECOR_COUNT);
        while (decorSprites.size() < target) {
            String texture = decorTextures.get(decorSprites.size() % decorTextures.size());
            DecorSprite sprite = new DecorSprite(texture, random, screenW, screenH, true);
            decorSprites.add(sprite);
            addChild(sprite.image);
        }
        while (decorSprites.size() > target) {
            DecorSprite sprite = decorSprites.remove(decorSprites.size() - 1);
            removeChild(sprite.image);
        }
    }

    private static void beginUntextured() {
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableTexture2D();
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

        private final Image image = new Image();
        private final Random random;

        private double x;
        private double y;
        private double scale;
        private double speed;
        private double baseAlpha;
        private int frame;
        private double frameElapsed;
        private double frameDuration;

        private DecorSprite(String path, Random random, double screenW, double screenH, boolean initial) {
            this.random = random;
            image.setSkipRenderIfTextureNotLoaded(true);
            SimulatorTexture.loadRemote(path, loaded -> {
                image.setEnabled(loaded != null);
                image.setTexture(loaded);
            });
            respawn(screenW, screenH, initial);
        }

        /**
         * Places the sprite for this frame. The sprite-sheet frame becomes the UV
         * window, and the edge fade becomes the element alpha, which the engine
         * multiplies with the absolute alpha of this element.
         */
        private void layout(double screenW, int frames) {
            double size = DECOR_BASE_SIZE * scale;
            double frameWidth = 1.0 / Math.max(frames, 1);
            image
                    .setMinUV(new V3(frame * frameWidth, 0.0))
                    .setMaxUV(new V3((frame + 1) * frameWidth, 1.0))
                    .setPos(x, y, 0.0)
                    .setSize(size, size, 0.0)
                    .setAlpha(alpha(screenW));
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
