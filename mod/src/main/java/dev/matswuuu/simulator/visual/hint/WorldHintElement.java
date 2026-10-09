package dev.matswuuu.simulator.visual.hint;

import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.V3;
import org.lwjgl.opengl.GL11;

public class WorldHintElement extends AbstractElement<WorldHintElement> {

    private static final double PULSE_DURATION = 2.0;
    private static final double ROTATION_SPEED = 0.5;
    private static final double RING_RADIUS = 1.5;
    private static final double RING_THICKNESS = 0.06;
    private static final int RING_SEGMENTS = 32;

    private final long startTime = System.nanoTime();

    private Color ringColor = new Color(0.2, 0.8, 1.0, 0.8);
    private double pulseMin = 0.85;
    private double pulseMax = 1.15;

    public WorldHintElement() {
        setOrigin(new V3(0.5, 0.5, 0.5));
        setFrustumCulling(false);
        setRenderSize(new V3(4, 4, 4));
        registerEvent(PreTransformEvent.class, event -> updateAnimation());
    }

    public WorldHintElement applyFrom(AbstractElement<?> source) {
        setPos(source.getPos());
        setSize(source.getSize());
        setOrigin(source.getOrigin());
        setAlign(source.getAlign());
        setScale(source.getScale());
        setRotation(source.getRotation());
        setOffset(source.getOffset());
        return this;
    }

    public WorldHintElement setRingColor(Color ringColor) {
        this.ringColor = ringColor;
        return this;
    }

    public WorldHintElement setPulseRange(double min, double max) {
        this.pulseMin = min;
        this.pulseMax = max;
        return this;
    }

    private void updateAnimation() {
        double elapsed = (System.nanoTime() - startTime) / 1_000_000_000.0;
        double pulse = (Math.sin(elapsed * Math.PI * 2 / PULSE_DURATION) + 1.0) / 2.0;
        double scale = pulseMin + (pulseMax - pulseMin) * pulse;
        setScale(scale);
        setRotationY(elapsed * ROTATION_SPEED * 360 % 360);
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {
        double elapsed = (System.nanoTime() - startTime) / 1_000_000_000.0;
        double pulse = (Math.sin(elapsed * Math.PI * 2 / PULSE_DURATION) + 1.0) / 2.0;
        double alpha = 0.3 + 0.5 * pulse;

        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(
                GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA,
                GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA
        );
        GlStateManager.depthMask(false);
        GlStateManager.disableCull();

        ringColor.apply(alpha);
        drawRing(elapsed);

        GlStateManager.enableCull();
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    private void drawRing(double elapsed) {
        Tessellator tessellator = Enginex.getTessellator();
        BufferBuilder buffer = tessellator.getBufferBuilder();

        double rotOffset = elapsed * 30;
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);

        for (int i = 0; i < RING_SEGMENTS; i++) {
            double angle1 = Math.toRadians(rotOffset + (360.0 * i / RING_SEGMENTS));
            double angle2 = Math.toRadians(rotOffset + (360.0 * (i + 1) / RING_SEGMENTS));

            double cos1 = Math.cos(angle1);
            double sin1 = Math.sin(angle1);
            double cos2 = Math.cos(angle2);
            double sin2 = Math.sin(angle2);

            buffer.pos(cos1 * RING_RADIUS, 0, sin1 * RING_RADIUS).color(ringColor.getIntR(), ringColor.getIntG(), ringColor.getIntB(), ringColor.getIntAlpha()).endVertex();
            buffer.pos(cos2 * RING_RADIUS, 0, sin2 * RING_RADIUS).color(ringColor.getIntR(), ringColor.getIntG(), ringColor.getIntB(), ringColor.getIntAlpha()).endVertex();
            buffer.pos(cos2 * (RING_RADIUS + RING_THICKNESS), 0, sin2 * (RING_RADIUS + RING_THICKNESS)).color(ringColor.getIntR(), ringColor.getIntG(), ringColor.getIntB(), ringColor.getIntAlpha()).endVertex();
            buffer.pos(cos1 * (RING_RADIUS + RING_THICKNESS), 0, sin1 * (RING_RADIUS + RING_THICKNESS)).color(ringColor.getIntR(), ringColor.getIntG(), ringColor.getIntB(), ringColor.getIntAlpha()).endVertex();
        }

        tessellator.draw();
    }
}
