package dev.matswuuu.simulator.tutorial.hint;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.util.VisualUtils;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.util.ColorUtil;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.event.HoverEvent;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.manager.InteractionManager;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.WorldPostContext;
import lombok.Getter;
import lombok.Setter;
import org.lwjgl.opengl.GL11;

import java.util.function.BooleanSupplier;

public class WorldHintElement extends AbstractElement<WorldHintElement> implements TutorialHint {

    private static final double PULSE_DURATION = 2;
    private static final float LINE_WIDTH = 3;
    private static final double TEXT_MARGIN = 2;
    private static final double HOVER_SPEED_MULTIPLIER = 2;
    private static final double HOVER_FADE_DURATION = 0.15;

    private Color cubeColor = AbstractMenu.TUTORIAL_HINT;
    private double pulseMin = 0.85;
    private double pulseMax = 1.15;

    private final Text textElement;
    @Setter
    private WorldHintTextSide textSide = WorldHintTextSide.RIGHT;

    private long lastFrameTime = System.nanoTime();
    private double pulsePhase;
    private boolean hovered;
    /**
     * Eases between 0 (not hovered) and 1 (hovered) so the speed and color do not snap.
     */
    private double hoverProgress;

    @Getter
    private AbstractElement<?> targetElement;
    private V3 targetLocation;
    /**
     * Size of the box drawn around {@link #targetLocation}, in blocks.
     */
    private V3 targetSize;
    private V3 targetOrigin = new V3(0.5, 0, 0.5);
    private V3 targetAlign = new V3();
    private V3 targetRotation = new V3();

    private final String key;
    private BooleanSupplier condition = () -> true;
    private boolean active;

    public WorldHintElement(String key) {
        this.key = key;
        this.textElement = new Text()
                .setShadow(true)
                .setScale(0.16)
                .setOrigin(new V3(0.5, 1, 0.5));

        addChild(textElement);
        VisualUtils.registerRotation(textElement);
        registerEvent(PreTransformEvent.class, event -> updateTransforms());
        registerEvent(HoverEvent.class, event -> hovered = event.isHover());
    }

    private void updateTransforms() {
        V3 center = getCubeCenter();

        if (targetElement != null) {
            setPos(targetElement.getPos());
            setSize(targetElement.getSize().multiply(16));
            setRenderSize(targetElement.getRenderSize());
            setOrigin(targetElement.getOrigin());
            setAlign(targetElement.getAlign());
            setRotation(targetElement.getRotation());
            setOffset(targetElement.getOffset());

            textElement.setOrigin(new V3(0.5, 1, 0.5));
            textElement.setPos(center.add(0, -size.getY() / 2 * pulseMax - TEXT_MARGIN, 0));
        } else if (targetLocation != null) {
            setPos(targetLocation);
            setOrigin(targetOrigin);
            setAlign(targetAlign);
            setRotation(targetRotation);
            setSize(targetSize.multiply(16));
            setRenderSize(VisualUtils.rotateSize(getSize(), targetRotation));

            V3 offset = VisualUtils.getCameraRightOffset(size.multiply(pulseMax), TEXT_MARGIN);
            boolean left = textSide == WorldHintTextSide.LEFT;
            textElement.setOrigin(new V3(left ? 1 : 0, 0.5, 0.5));
            textElement.setPos(getCubeCenter().add(left ? offset.multiply(-1) : offset));
        }

        // Local -Y points up in world contexts; keep the text bottom above the cube at its largest pulse.
        // Wrap width is in unscaled font pixels; the text faces the camera, so use the wider horizontal side.
        textElement.setClientAutoSkip(Math.max(size.getX(), size.getZ()) / textElement.getScale().getX());
    }

    public void setTargetElement(AbstractElement<?> targetElement) {
        this.targetElement = targetElement;
        updateTransforms();
    }

    public WorldHintElement setText(String text) {
        textElement.setValue(UIHintElement.formatText(text, cubeColor));
        return this;
    }

    public void setTargetLocation(V3 targetLocation, V3 targetSize) {
        this.targetLocation = targetLocation;
        this.targetSize = targetSize;
        updateTransforms();
    }

    /**
     * Placement of the box drawn around {@link #targetLocation}.
     *
     * @param origin   point of the box placed at the location, relative to the box size
     * @param align    alignment of the box relative to its parent
     * @param rotation rotation of the box in degrees
     */
    public void setTargetTransform(V3 origin, V3 align, V3 rotation) {
        this.targetOrigin = origin;
        this.targetAlign = align;
        this.targetRotation = rotation;
        updateTransforms();
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {
        long now = System.nanoTime();
        double delta = (now - lastFrameTime) / 1_000_000_000.0;
        lastFrameTime = now;

        double hoverStep = delta / HOVER_FADE_DURATION;
        hoverProgress = hovered
                ? Math.min(1.0, hoverProgress + hoverStep)
                : Math.max(0.0, hoverProgress - hoverStep);

        // Advance the phase instead of deriving it from absolute time, so changing speed does not jump.
        double speed = 1.0 + (HOVER_SPEED_MULTIPLIER - 1.0) * hoverProgress;
        pulsePhase = (pulsePhase + delta * speed / PULSE_DURATION) % 1.0;
        double pulse = (Math.sin(pulsePhase * Math.PI * 2) + 1.0) / 2.0;
        double scale = pulseMin + (pulseMax - pulseMin) * pulse;

        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(
                GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA,
                GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA
        );
        GlStateManager.depthMask(false);
        GlStateManager.disableDepth();
        GlStateManager.disableCull();
        GlStateManager.glLineWidth(LINE_WIDTH);

        V3 center = getCubeCenter();
        GlStateManager.translate(center.getX(), center.getY(), center.getZ());
        GlStateManager.scale(scale, scale, scale);

        drawCube(hovered
                ? ColorUtil.lighten(cubeColor, 40)
                : cubeColor);

        GlStateManager.glLineWidth(1.0f);
        GlStateManager.enableCull();
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    @Override
    public void postRender(double partialTicks, double mouseX, double mouseY, boolean isInteractive, InteractionManager interactionManager) {
        // Children (the text) render here; keep them visible through blocks like the cube.
        GlStateManager.disableDepth();
        super.postRender(partialTicks, mouseX, mouseY, isInteractive, interactionManager);
        GlStateManager.enableDepth();
    }

    /**
     * Center of the target's box in this element's local space. World contexts mirror X and Y,
     * so on those axes the center is not at {@code size / 2}.
     */
    private V3 getCubeCenter() {
        return new V3(
                size.getX() * (2 * origin.getX() - 0.5),
                size.getY() * (2 * origin.getY() - 0.5),
                size.getZ() / 2
        );
    }

    private void drawCube(Color color) {
        Tessellator tessellator = Enginex.getTessellator();
        BufferBuilder buffer = tessellator.getBufferBuilder();

        double sx = getSize().getX() / 2;
        double sy = getSize().getY() / 2;
        double sz = getSize().getZ() / 2;

        buffer.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);

        int r = color.getIntR();
        int g = color.getIntG();
        int b = color.getIntB();
        int a = color.getIntAlpha();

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

    private static void line(BufferBuilder buffer,
                             double x1, double y1, double z1,
                             double x2, double y2, double z2,
                             int r, int g, int b, int a) {
        buffer.pos(x1, y1, z1).color(r, g, b, a).endVertex();
        buffer.pos(x2, y2, z2).color(r, g, b, a).endVertex();
    }

    @Override
    public String getKey() {
        return key;
    }

    @Override
    public boolean isConditionMet() {
        return condition.getAsBoolean();
    }

    public WorldHintElement setCondition(BooleanSupplier condition) {
        this.condition = condition;
        return this;
    }

    @Override
    public boolean isActive() {
        return active;
    }

    @Override
    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public boolean isTargetHovered() {
        return targetElement.getHover3d();
    }

    @Override
    public void start() {
        WorldPostContext.add(this);
    }

    @Override
    public void remove() {
        WorldPostContext.remove(this);
    }

}
