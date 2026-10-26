package dev.matswuuu.simulator.tutorial;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.util.VisualUtils;
import dev.xdark.clientapi.entity.Entity;
import dev.xdark.clientapi.entity.EntityLiving;
import dev.xdark.clientapi.entity.FakeEntityLiving;
import dev.xdark.clientapi.math.AxisAlignedBB;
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
import gg.cristalix.enginex.util.EntityUtil;
import lombok.Getter;
import org.lwjgl.opengl.GL11;

public class WorldHintElement extends AbstractElement<WorldHintElement> implements TutorialHint {

    private static final double PULSE_DURATION = 2;
    private static final float LINE_WIDTH = 3;
    private static final double TEXT_MARGIN = 2;
    private static final double HOVER_SPEED_MULTIPLIER = 2;
    private static final double HOVER_FADE_DURATION = 0.15;
    /**
     * Box drawn around a location target: one block.
     */
    private static final V3 LOCATION_BOX_SIZE = new V3(16, 16, 16);

    private long lastFrameTime = System.nanoTime();
    private double pulsePhase;
    private boolean hovered;
    /**
     * Eases between 0 (not hovered) and 1 (hovered) so the speed and color do not snap.
     */
    private double hoverProgress;
    @Getter
    private final Text text;

    private Color cubeColor = AbstractMenu.TUTORIAL_HINT;
    private double pulseMin = 0.85;
    private double pulseMax = 1.15;

    private AbstractElement<?> targetElement;
    private Entity targetEntity;
    private V3 targetLocation;

    private TutorialSequence sequence;
    /**
     * A required hint is not dismissed by right-clicking it: it stays in the world until
     * {@link #complete()} is called.
     */
    @Getter
    private boolean required;
    private boolean active;

    public WorldHintElement() {
        this.text = new Text()
                .setShadow(true)
                .setColor(cubeColor)
                .setScale(0.16)
                .setOrigin(new V3(0.5, 1, 0.5));

        addChild(text);
        VisualUtils.registerRotation(text);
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

            text.setOrigin(new V3(0.5, 1, 0.5));
            text.setPos(center.add(0, -size.getY() / 2 * pulseMax - TEXT_MARGIN, 0));
        } else if (targetEntity != null) {
            AxisAlignedBB boundingBox = targetEntity.getEntityBoundingBox();
            // Interpolate like the entity renderer does, otherwise the box lags behind moving entities.
            setPos(new V3(EntityUtil.interpolateEntityPosition(targetEntity, Enginex.getRenderPartialTicks())));
            // Entity position is the bottom center of its hitbox.
            setOrigin(new V3(0.5, 0, 0.5));
            setSize(new V3(
                    boundingBox.getMaxX() - boundingBox.getMinX(),
                    boundingBox.getMaxY() - boundingBox.getMinY(),
                    boundingBox.getMaxZ() - boundingBox.getMinZ()
            ).multiply(16));
            setRenderSize(getSize());

            text.setOrigin(new V3(0, 0.5, 0.5));
            text.setPos(center.add(VisualUtils.getCameraRightOffset(size.multiply(pulseMax), TEXT_MARGIN)));
        } else if (targetLocation != null) {
            setPos(targetLocation);
            // Same anchoring as an entity: the location is the bottom center of the box.
            setOrigin(new V3(0.5, 0, 0.5));
            setSize(LOCATION_BOX_SIZE);
            setRenderSize(getSize());

            text.setOrigin(new V3(0, 0.5, 0.5));
            text.setPos(center.add(VisualUtils.getCameraRightOffset(size.multiply(pulseMax), TEXT_MARGIN)));
        }

        // Local -Y points up in world contexts; keep the text bottom above the cube at its largest pulse.
        // Wrap width is in unscaled font pixels; the text faces the camera, so use the wider horizontal side.
        text.setClientAutoSkip(Math.max(size.getX(), size.getZ()) / text.getScale().getX() / 2);
    }

    public void setCubeColor(Color cubeColor) {
        this.cubeColor = cubeColor;
        text.setColor(cubeColor);
    }

    public void setTargetElement(AbstractElement<?> targetElement) {
        this.targetElement = targetElement;
        updateTransforms();
    }

    public void setTargetEntity(Entity targetEntity) {
        this.targetEntity = targetEntity;
        updateTransforms();
    }

    public void setTargetLocation(V3 targetLocation) {
        this.targetLocation = targetLocation;
        updateTransforms();
    }

    public WorldHintElement setRequired(boolean required) {
        this.required = required;
        return this;
    }

    /**
     * Removes this hint from the world; a no-op if it is not shown.
     */
    public void complete() {
//        WorldHintService.get().hide(this);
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

    private static void line(BufferBuilder buffer, double x1, double y1, double z1, double x2, double y2, double z2, int r, int g, int b, int a) {
        buffer.pos(x1, y1, z1).color(r, g, b, a).endVertex();
        buffer.pos(x2, y2, z2).color(r, g, b, a).endVertex();
    }

    @Override
    public boolean isActive() {
        return active;
    }

    @Override
    public TutorialHint setActive(boolean active) {
        this.active = active;
        return this;
    }

    @Override
    public void setSequence(TutorialSequence tutorialSequence) {
        this.sequence = tutorialSequence;
    }

    @Override
    public boolean isTargetHovered() {
        return getHover3d();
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
