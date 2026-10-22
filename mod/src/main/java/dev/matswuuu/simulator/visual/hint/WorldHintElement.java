package dev.matswuuu.simulator.visual.hint;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.util.VisualUtils;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.event.AbstractEvent;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;
import lombok.Setter;
import org.lwjgl.opengl.GL11;

public class WorldHintElement extends AbstractElement<WorldHintElement> {

    private static final double PULSE_DURATION = 2.0;
    private static final float LINE_WIDTH = 2.0f;

    private final long startTime = System.nanoTime();
    @Getter
    private final Text text;

    private Color cubeColor = AbstractMenu.TUTORIAL_HINT;
    private double pulseMin = 0.85;
    private double pulseMax = 1.15;

    private AbstractElement<?> target;
    /**
     * A required hint is not dismissed by right-clicking it: it stays in the world until
     * {@link #complete()} is called.
     */
    @Getter
    private boolean required;

    public WorldHintElement() {
        this.text = new Text()
                .setOrigin(new V3(0.5, 0.5, 0.5))
                .setAlign(new V3(0.5, 0.5, 0.5));

        addChild(text);
        VisualUtils.registerRotation(text);
        registerEvent(PreTransformEvent.class, event -> updateTransforms());
    }

    private void updateTransforms() {
        if (target != null) {
            setPos(target.getPos());
            setSize(target.getSize().multiply(16));
            setRenderSize(target.getRenderSize());
            setAlign(target.getAlign());
            setRotation(target.getRotation());
            setOffset(target.getOffset());
            text.setPos(new V3(0, size.getY() + 0.5, 0));
        }
    }

    public void setTarget(AbstractElement<?> target) {
        this.target = target;
        updateTransforms();
    }

    public WorldHintElement setRequired(boolean required) {
        this.required = required;
        return this;
    }

    /**
     * Completes this hint when the target fires the given event. Requires the target to be
     * set; for actions that do not surface as an event on the target, call {@link #complete()}.
     */
    public <E extends AbstractEvent> WorldHintElement completeOn(Class<E> eventClass) {
        if (target == null) {
            throw new IllegalStateException("World hint has no target to complete on");
        }
        target.registerEvent(eventClass, event -> complete());
        return this;
    }

    /**
     * Removes this hint from the world; a no-op if it is not shown.
     */
    public void complete() {
        WorldHintService.get().hide(this);
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {
        double elapsed = (System.nanoTime() - startTime) / 1_000_000_000.0;
        double pulse = (Math.sin(elapsed * Math.PI * 2 / PULSE_DURATION) + 1.0) / 2.0;
        double scale = pulseMin + (pulseMax - pulseMin) * pulse;

        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(
                GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA,
                GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA
        );
        GlStateManager.depthMask(false);
        GlStateManager.disableCull();
        GlStateManager.glLineWidth(LINE_WIDTH);

        GlStateManager.scale(scale, scale, scale);

        double alpha = 0.4 + 0.4 * pulse;
        cubeColor.apply(alpha);
        drawCube();

        GlStateManager.glLineWidth(1.0f);
        GlStateManager.enableCull();
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    private void drawCube() {
        Tessellator tessellator = Enginex.getTessellator();
        BufferBuilder buffer = tessellator.getBufferBuilder();

        double sx = getSize().getX();
        double sy = getSize().getY();
        double sz = getSize().getZ();
        int r = cubeColor.getIntR();
        int g = cubeColor.getIntG();
        int b = cubeColor.getIntB();
        int a = cubeColor.getIntAlpha();

        buffer.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);

        line(buffer, -sx, -sy, -sz, sx, -sy, -sz, r, g, b, a);
        line(buffer, sx, -sy, -sz, sx, sy, -sz, r, g, b, a);
        line(buffer, sx, sy, -sz, -sx, sy, -sz, r, g, b, a);
        line(buffer, -sx, sy, -sz, -sx, -sy, -sz, r, g, b, a);

        line(buffer, -sx, -sy, sz, sx, -sy, sz, r, g, b, a);
        line(buffer, sx, -sy, sz, sx, sy, sz, r, g, b, a);
        line(buffer, sx, sy, sz, -sx, sy, sz, r, g, b, a);
        line(buffer, -sx, sy, sz, -sx, -sy, sz, r, g, b, a);

        line(buffer, -sx, -sy, -sz, -sx, -sy, sz, r, g, b, a);
        line(buffer, sx, -sy, -sz, sx, -sy, sz, r, g, b, a);
        line(buffer, sx, sy, -sz, sx, sy, sz, r, g, b, a);
        line(buffer, -sx, sy, -sz, -sx, sy, sz, r, g, b, a);

        tessellator.draw();
    }

    private static void line(BufferBuilder buffer, double x1, double y1, double z1, double x2, double y2, double z2, int r, int g, int b, int a) {
        buffer.pos(x1, y1, z1).color(r, g, b, a).endVertex();
        buffer.pos(x2, y2, z2).color(r, g, b, a).endVertex();
    }
}
