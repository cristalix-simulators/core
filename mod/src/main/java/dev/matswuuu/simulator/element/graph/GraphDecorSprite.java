package dev.matswuuu.simulator.element.graph;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

import java.util.Random;

/**
 * One decor sprite: it drifts diagonally across the viewport and slowly brightens, and
 * once it has left the screen it respawns above the top edge.
 *
 * <p>The texture path is resolved to a {@link ResourceLocation} once, here in the
 * constructor, and {@link #getLocation()} is what the scene renderer binds. Resolving per
 * frame instead would register the path and enqueue a download for every sprite on every
 * frame, which is a download queue a remote path cannot keep up with.
 */
public class GraphDecorSprite {

    private static final double BASE_SIZE = 64;
    private static final double MIN_SCALE = 0.4;
    private static final double MAX_SCALE = 3.5;
    private static final double MAX_SPEED = 0.35;
    private static final double MIN_BRIGHTNESS = 0.1;
    private static final double MAX_BRIGHTNESS = 0.5;
    private static final double MARGIN = 400;
    private static final int FRAME_DELAY = 4;

    /** The path this sprite cycles, kept as the identity of the sprite. */
    @Getter
    private final String texture;

    /** The resolved path, {@code null} when the path is empty. This is the bound texture. */
    @Getter
    private final ResourceLocation location;

    /**
     * Frames in the sheet this sprite cycles, floored at {@code 1}. The sprite owns it
     * because {@link #respawn} seeds the starting frame out of it, and the draw maps a
     * frame to a u window of {@code 1 / frameCount}: a seed from any other range lands
     * outside the sheet.
     */
    private final int frameCount;

    private final Random random;

    @Getter
    private double posX;

    @Getter
    private double posY;

    @Getter
    private double scale;
    private double brightness;

    @Getter
    private int frame;

    private double speed;
    private double frameTime;
    private double frameDelay;

    public GraphDecorSprite(String texture, Random random, V3 viewSize, int frameCount) {
        this.texture = texture;
        this.location = SimulatorTexture.resolve(texture);
        this.frameCount = Math.max(1, frameCount);
        this.random = random;
        respawn(viewSize, true);
    }

    public void advance(double partialTicks, V3 viewSize) {
        posX -= speed * partialTicks;
        posY += speed * partialTicks;

        if (frameCount > 1) {
            frameTime += partialTicks;
            if (frameTime >= frameDelay) {
                frameTime = 0;
                frame = (frame + 1) % frameCount;
            }
        }

        double size = BASE_SIZE * scale;
        boolean goneLeft = posX + size < -MARGIN;
        boolean goneDown = posY - size > viewSize.getY() + MARGIN;

        if (goneLeft || goneDown) {
            respawn(viewSize, false);
        }
    }

    /** @param anywhere true on start, otherwise all the sprites would file in along the top at once */
    private void respawn(V3 viewSize, boolean anywhere) {
        scale = MIN_SCALE + random.nextDouble() * (MAX_SCALE - MIN_SCALE);

        speed = Math.min(MAX_SPEED, (random.nextDouble() * MAX_SPEED * 2) / scale);

        brightness = Math.min(MAX_BRIGHTNESS, MIN_BRIGHTNESS + random.nextDouble());

        // The starting frame must be a frame of this sheet. The draw turns it into the u
        // window [frame / frameCount, (frame + 1) / frameCount], and the texture wraps by
        // default, so a seed outside the sheet does not fail loudly: the window wraps round
        // to a whole number of sheets and the sprite draws the very same image again. A
        // single-frame sheet has no advance() wrap to correct it either, so the seed is
        // the only thing keeping the window inside the texture.
        frame = random.nextInt(frameCount);
        frameDelay = FRAME_DELAY + random.nextDouble() * FRAME_DELAY;
        frameTime = 0;

        double size = BASE_SIZE * scale;
        posX = random.nextDouble() * viewSize.getX();
        posY = anywhere
                ? random.nextDouble() * viewSize.getY()
                : -size - random.nextDouble() * MARGIN;
    }

    /** Fades out towards the side edges of the screen. */
    public double fadedBrightness(V3 viewSize) {
        double half = viewSize.getX() / 2;
        if (half <= 0) return brightness;

        double center = posX + BASE_SIZE * scale / 2;
        double toEdge = Math.min(center, viewSize.getX() - center);

        return Math.max(brightness * (toEdge / half), 0);
    }

}
