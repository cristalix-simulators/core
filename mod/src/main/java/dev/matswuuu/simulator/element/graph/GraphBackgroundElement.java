package dev.matswuuu.simulator.element.graph;

import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Graph scene background extracted from {@code wada-mod.jar}.
 *
 * <p>Covers three wada renderers in one element:
 * <ul>
 * <li>scene texture with parallax and {@link GraphBackgroundMode}
 * ({@code h.c.d}: TILE repeat vs FILL cover, {@code backgroundParallax} 0.25,
 * source size 1920x1080);</li>
 * <li>dotted grid ({@code h.c.a}): 50px spacing, up to 4px points fading
 * with distance from the view center, grey {@code 0.62} alpha;</li>
 * <li>drifting decor sprites ({@code h.c.d}): {@code decorCount} 18 items,
 * {@code decorFrames} horizontal sprite-sheet frames, ~64px base size,
 * alpha fading at screen edges;</li>
 * <li>node halo diamonds ({@code h.c.a}): diamond quads around taken nodes,
 * half-size {@code nodeSize * 0.85}.</li>
 * </ul>
 */
public class GraphBackgroundElement extends Container {

    private static final double DOTTED_SPACING = 50.0;
    private static final double DOTTED_MAX_POINT_SIZE = 4.0;
    private static final double DOTTED_BASE_ALPHA = 0.62;
    private static final double HALO_SCALE = 0.85;
    private static final double DECOR_BASE_SIZE = 64.0;
    private static final double DEFAULT_PARALLAX = 0.25;
    private static final int DEFAULT_SOURCE_WIDTH = 1920;
    private static final int DEFAULT_SOURCE_HEIGHT = 1080;
    private static final int DEFAULT_DECOR_COUNT = 18;

    private final Image backgroundImage = new Image();
    private final List<Image> decorImages = new ArrayList<Image>();
    private final List<DecorSprite> decorSprites = new ArrayList<DecorSprite>();
    private final List<NodeHalo> halos = new ArrayList<NodeHalo>();
    private final Random random = new Random();

    private String backgroundTexture;
    private double backgroundParallax = DEFAULT_PARALLAX;
    private GraphBackgroundMode backgroundMode = GraphBackgroundMode.FILL;
    private int backgroundWidth = DEFAULT_SOURCE_WIDTH;
    private int backgroundHeight = DEFAULT_SOURCE_HEIGHT;

    private final List<String> decorTextures = new ArrayList<String>();
    private int decorCount = DEFAULT_DECOR_COUNT;
    private int decorFrames = 1;

    private boolean dottedBackground = true;

    private V3 treeOffset = new V3();
    private double zoom = 1.0;

    public GraphBackgroundElement() {
        backgroundImage.setOriginAndAlign(Relative.CENTER);
        backgroundImage.setEnabled(false);
        addChild(backgroundImage);
    }

    public GraphBackgroundElement setBackgroundTexture(String texture) {
        this.backgroundTexture = texture;
        if (texture == null || texture.isEmpty()) {
            backgroundImage.setEnabled(false);
        } else {
            backgroundImage.setEnabled(true);
            backgroundImage.setTexture(ResourceLocation.of(texture));
        }
        refreshBackgroundTransform();
        return this;
    }

    public GraphBackgroundElement setBackgroundParallax(double parallax) {
        this.backgroundParallax = parallax;
        refreshBackgroundTransform();
        return this;
    }

    public GraphBackgroundElement setBackgroundMode(GraphBackgroundMode mode) {
        this.backgroundMode = mode == null ? GraphBackgroundMode.FILL : mode;
        refreshBackgroundTransform();
        return this;
    }

    public GraphBackgroundElement setBackgroundSourceSize(int width, int height) {
        this.backgroundWidth = Math.max(1, width);
        this.backgroundHeight = Math.max(1, height);
        refreshBackgroundTransform();
        return this;
    }

    public GraphBackgroundElement setDecorTextures(List<String> textures) {
        this.decorTextures.clear();
        if (textures != null) {
            for (String texture : textures) {
                if (texture != null && !texture.isEmpty()) {
                    this.decorTextures.add(texture);
                }
            }
        }
        refreshDecor();
        return this;
    }

    public GraphBackgroundElement addDecorTexture(String texture) {
        if (texture != null && !texture.isEmpty()) {
            this.decorTextures.add(texture);
        }
        refreshDecor();
        return this;
    }

    public GraphBackgroundElement setDecorCount(int decorCount) {
        this.decorCount = Math.max(0, decorCount);
        refreshDecor();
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
        refreshBackgroundTransform();
        return this;
    }

    public GraphBackgroundElement setZoom(double zoom) {
        this.zoom = zoom <= 0 ? 1.0 : zoom;
        refreshBackgroundTransform();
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

    /** Advances decor drift. Call every frame with {@code deltaSeconds}. */
    public void tick(double deltaSeconds) {
        if (deltaSeconds <= 0 || decorSprites.isEmpty()) {
            return;
        }
        V3 size = getSize();
        for (DecorSprite sprite : decorSprites) {
            sprite.x += sprite.velocityX * deltaSeconds;
            sprite.y += sprite.velocityY * deltaSeconds;
            if (size != null) {
                if (sprite.x < -DECOR_BASE_SIZE) {
                    sprite.x = size.getX() + DECOR_BASE_SIZE;
                } else if (sprite.x > size.getX() + DECOR_BASE_SIZE) {
                    sprite.x = -DECOR_BASE_SIZE;
                }
                if (sprite.y < -DECOR_BASE_SIZE) {
                    sprite.y = size.getY() + DECOR_BASE_SIZE;
                } else if (sprite.y > size.getY() + DECOR_BASE_SIZE) {
                    sprite.y = -DECOR_BASE_SIZE;
                }
            }
        }
        syncDecorImages();
    }

    @Override
    public GraphBackgroundElement setSize(V3 size) {
        super.setSize(size);
        refreshBackgroundTransform();
        refreshDecorBounds();
        return this;
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {
        if (dottedBackground) {
            renderHalos();
            renderDottedGrid();
        }
        super.render(partialTicks, mouseX, mouseY);
    }

    private void refreshBackgroundTransform() {
        V3 size = getSize();
        if (size == null || backgroundTexture == null || backgroundTexture.isEmpty()) {
            return;
        }
        double screenW = size.getX();
        double screenH = size.getY();
        if (screenW <= 0 || screenH <= 0) {
            return;
        }
        double parallaxX = -treeOffset.getX() * backgroundParallax;
        double parallaxY = -treeOffset.getY() * backgroundParallax;

        backgroundImage.setRepeat(backgroundMode == GraphBackgroundMode.TILE);
        if (backgroundMode == GraphBackgroundMode.TILE) {
            backgroundImage.setTileSize(16.0);
            backgroundImage.setSize(new V3(screenW, screenH));
            backgroundImage.setPos(new V3(parallaxX % 16.0, parallaxY % 16.0));
            return;
        }

        double scale = 1.0;
        double sourceW = backgroundWidth;
        double sourceH = backgroundHeight;
        if (backgroundMode == GraphBackgroundMode.FILL) {
            scale = Math.max(screenW / sourceW, screenH / sourceH);
        } else if (backgroundMode == GraphBackgroundMode.FILL_WIDTH) {
            scale = screenW / sourceW;
        } else if (backgroundMode == GraphBackgroundMode.FILL_HEIGHT) {
            scale = screenH / sourceH;
        } else {
            scale = 1.0;
        }
        double imageW = sourceW * scale;
        double imageH = sourceH * scale;
        backgroundImage.setSize(new V3(imageW, imageH));
        backgroundImage.setPos(new V3(
                (screenW - imageW) / 2.0 + clampParallax(parallaxX, imageW, screenW),
                (screenH - imageH) / 2.0 + clampParallax(parallaxY, imageH, screenH)
        ));
    }

    private double clampParallax(double parallax, double imageSize, double screenSize) {
        double overflow = Math.max(0.0, (imageSize - screenSize) / 2.0);
        if (overflow <= 0) {
            return parallax * 0.35;
        }
        return Math.max(-overflow, Math.min(overflow, parallax));
    }

    private void refreshDecor() {
        for (Image image : decorImages) {
            removeChild(image);
        }
        decorImages.clear();
        decorSprites.clear();
        int target = Math.min(decorCount, 64);
        if (decorTextures.isEmpty() || target <= 0) {
            return;
        }
        V3 size = getSize();
        double screenW = size == null ? 800 : Math.max(1, size.getX());
        double screenH = size == null ? 600 : Math.max(1, size.getY());
        for (int i = 0; i < target; i++) {
            String texture = decorTextures.get(i % decorTextures.size());
            DecorSprite sprite = new DecorSprite(
                    random.nextDouble() * screenW,
                    random.nextDouble() * screenH,
                    0.5 + random.nextDouble() * 0.9,
                    (random.nextDouble() - 0.5) * 8.0,
                    (random.nextDouble() - 0.5) * 8.0,
                    random.nextInt(Math.max(1, decorFrames))
            );
            decorSprites.add(sprite);
            Image image = new Image(ResourceLocation.of(texture));
            image.setOriginAndAlign(Relative.CENTER);
            decorImages.add(image);
            addChild(image);
        }
        syncDecorImages();
    }

    private void refreshDecorBounds() {
        if (decorSprites.isEmpty()) {
            return;
        }
        V3 size = getSize();
        if (size == null) {
            return;
        }
        for (DecorSprite sprite : decorSprites) {
            sprite.x = Math.min(Math.max(sprite.x, -DECOR_BASE_SIZE), size.getX() + DECOR_BASE_SIZE);
            sprite.y = Math.min(Math.max(sprite.y, -DECOR_BASE_SIZE), size.getY() + DECOR_BASE_SIZE);
        }
        syncDecorImages();
    }

    private void syncDecorImages() {
        V3 size = getSize();
        double screenW = size == null ? 800 : Math.max(1, size.getX());
        double screenH = size == null ? 600 : Math.max(1, size.getY());
        for (int i = 0; i < decorSprites.size() && i < decorImages.size(); i++) {
            DecorSprite sprite = decorSprites.get(i);
            Image image = decorImages.get(i);
            double drawSize = DECOR_BASE_SIZE * sprite.scale;
            image.setSize(new V3(drawSize, drawSize));
            image.setPos(new V3(sprite.x, sprite.y));
            if (decorFrames > 1) {
                double frameWidth = 1.0 / decorFrames;
                image.setMinUV(new V3(sprite.frame * frameWidth, 0));
                image.setMaxUV(new V3((sprite.frame + 1) * frameWidth, 1));
            }
            double edgeFade = edgeFade(sprite.x, sprite.y, screenW, screenH);
            image.setColor(new Color(1.0, 1.0, 1.0, edgeFade * getAbsoluteAlpha()));
        }
    }

    private double edgeFade(double x, double y, double screenW, double screenH) {
        double fadeX = Math.min(1.0, Math.min(x, screenW - x) / 64.0);
        double fadeY = Math.min(1.0, Math.min(y, screenH - y) / 64.0);
        return Math.max(0.0, Math.min(1.0, Math.min(fadeX, fadeY)));
    }

    private void renderHalos() {
        if (halos.isEmpty()) {
            return;
        }
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableTexture2D();
        Palette.GREY_MIDDLE.alpha(0.5 * getAbsoluteAlpha()).apply();

        Tessellator tessellator = Enginex.getTessellator();
        BufferBuilder buffer = tessellator.getBufferBuilder();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
        for (NodeHalo halo : halos) {
            double half = halo.nodeSize * HALO_SCALE / 2.0;
            double centerX = halo.x + treeOffset.getX();
            double centerY = halo.y + treeOffset.getY();
            buffer.pos(centerX, centerY - half, 0).endVertex();
            buffer.pos(centerX + half, centerY, 0).endVertex();
            buffer.pos(centerX, centerY + half, 0).endVertex();
            buffer.pos(centerX - half, centerY, 0).endVertex();
        }
        tessellator.draw();

        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.color(1, 1, 1, 1);
    }

    private void renderDottedGrid() {
        V3 size = getSize();
        if (size == null || zoom <= 0) {
            return;
        }
        double screenW = size.getX();
        double screenH = size.getY();
        if (screenW <= 0 || screenH <= 0) {
            return;
        }
        double spacing = DOTTED_SPACING * zoom;
        if (spacing <= 0) {
            return;
        }
        double offsetX = treeOffset.getX() % spacing;
        double offsetY = treeOffset.getY() % spacing;
        double centerX = screenW / 2.0;
        double centerY = screenH / 2.0;
        double maxDistance = Math.sqrt(centerX * centerX + centerY * centerY);

        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableTexture2D();

        Tessellator tessellator = Enginex.getTessellator();
        BufferBuilder buffer = tessellator.getBufferBuilder();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
        for (double y = offsetY - spacing; y < screenH + spacing; y += spacing) {
            for (double x = offsetX - spacing; x < screenW + spacing; x += spacing) {
                double distance = Math.sqrt((x - centerX) * (x - centerX) + (y - centerY) * (y - centerY));
                double fade = Math.max(0.0, 1.0 - (distance / Math.max(1.0, maxDistance)) * 2.0);
                if (fade <= 0.02) {
                    continue;
                }
                double pointSize = DOTTED_MAX_POINT_SIZE * fade * zoom;
                if (pointSize <= 0.2) {
                    continue;
                }
                double half = pointSize / 2.0;
                Palette.GREY_MIDDLE.alpha(DOTTED_BASE_ALPHA * fade * getAbsoluteAlpha()).apply();
                buffer.pos(x - half, y - half, 0).endVertex();
                buffer.pos(x + half, y - half, 0).endVertex();
                buffer.pos(x + half, y + half, 0).endVertex();
                buffer.pos(x - half, y + half, 0).endVertex();
            }
        }
        tessellator.draw();

        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.color(1, 1, 1, 1);
    }

    /** Diamond halo marker for a taken graph node. */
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
        double x;
        double y;
        final double scale;
        final double velocityX;
        final double velocityY;
        final int frame;

        DecorSprite(double x, double y, double scale, double velocityX, double velocityY, int frame) {
            this.x = x;
            this.y = y;
            this.scale = scale;
            this.velocityX = velocityX;
            this.velocityY = velocityY;
            this.frame = frame;
        }
    }
}
