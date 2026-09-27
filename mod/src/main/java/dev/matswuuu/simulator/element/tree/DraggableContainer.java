package dev.matswuuu.simulator.element.tree;

import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.easing.EasingFunc;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.mask.Mask;
import gg.cristalix.enginex.event.input.MouseWheelEvent;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.util.GLUtils;
import lombok.Setter;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;

public class DraggableContainer<T> extends Mask {

    private static final double FOCUS_DURATION = 0.25;

    private final Container context;
    private final List<Connection> connections = new ArrayList<>();

    @Setter
    private Function<T, AbstractElement<?>> nodeFactory = o -> new Container();
    @Setter
    private BiConsumer<AbstractElement<?>, AbstractElement<?>> lineRenderer = this::renderLine;
    @Setter
    private double minScale = 0.1;
    @Setter
    private double maxScale = 1.4;

    private V3 minPos = new V3();
    private V3 maxPos = new V3();
    private V3 pressOffset = new V3();
    private V3 pressMousePos = new V3();
    private boolean pressed;

    public DraggableContainer() {
        this.context = new Container()
                .setOriginAndAlign(Relative.CENTER);
        super.addChild(context);

        context.registerEvent(PreRenderEvent.class, event -> renderConnections());

        registerEvent(MouseWheelEvent.class, event -> {
            if (pressed) return;
            double scale = context.getScale().getX();
            scale += event.getDWheel() / 1200d;
            scale = Math.min(Math.max(scale, minScale), maxScale);
            context.setScale(new V3(scale, scale, scale));
        });
    }

    @Override
    public Mask setSize(V3 size) {
        return super.setSize(size);
    }

    public void setContextScale(double scale) {
        context.setScale(new V3(scale, scale, scale));
    }

    public V3 getContextPos() {
        return context.getPos();
    }

    public V3 getContextScale() {
        return context.getScale();
    }

    public List<AbstractElement<?>> getNodeElements() {
        return new ArrayList<>(context.getChildren());
    }

    /**
     * Moves the camera so {@code node} sits in the middle of the viewport, zooming to
     * {@code targetScale} on the way. The target is clamped into the same pan limits as
     * dragging, so an edge node may land off-centre instead of centred.
     */
    public void focusOn(AbstractElement<?> node, double targetScale) {
        double scale = Math.min(Math.max(targetScale, minScale), maxScale);
        V3 anchor = getNodeCenter(node);
        V3 size = context.getSize();

        V3 from = copyOf(context.getPos());
        V3 fromScale = copyOf(context.getScale());

        updateBounds(scale);

        double targetX = (size.getX() / 2 - anchor.getX()) * scale;
        double targetY = (size.getY() / 2 - anchor.getY()) * scale;
        V3 target = new V3(
                Math.min(Math.max(targetX, minPos.getX()), maxPos.getX()),
                Math.min(Math.max(targetY, minPos.getY()), maxPos.getY()),
                0
        );

        Animation.play(context, "camera", FOCUS_DURATION, EasingFunc.EASE_OUT_CIRC, (element, progress) -> {
            element.setPos(new V3(
                    from.getX() + (target.getX() - from.getX()) * progress,
                    from.getY() + (target.getY() - from.getY()) * progress,
                    0
            ));
            element.setScale(new V3(
                    fromScale.getX() + (scale - fromScale.getX()) * progress,
                    fromScale.getY() + (scale - fromScale.getY()) * progress,
                    fromScale.getZ() + (scale - fromScale.getZ()) * progress
            ));
        });
    }

    private static V3 copyOf(V3 vector) {
        return new V3(vector.getX(), vector.getY(), vector.getZ());
    }

    @Override
    public Mask addChild(AbstractElement<?>... elements) {
        context.addChild(elements);
        updateBounds();
        return this;
    }

    private void updateBounds() {
        updateBounds(getContextScale().getX());
    }

    private void updateBounds(double scale) {
        double minX = -150;
        double minY = -150;
        double maxX = 150;
        double maxY = 150;
        for (AbstractElement<?> element : context.getChildren()) {
            V3 pos = element.getPos();
            minX = Math.min(pos.getX(), minX);
            minY = Math.min(pos.getY(), minY);
            maxX = Math.max(pos.getX(), maxX);
            maxY = Math.max(pos.getY(), maxY);
        }

        double scaleFactor = 1 / scale;
        this.maxPos = new V3(minX, minY, 0).multiply(scaleFactor).add(-50, -50, 0).multiply(-1);
        this.minPos = new V3(maxX, maxY, 0).multiply(scaleFactor).add(50, 50, 0).multiply(-1);
    }

    private void updateMove() {
        V3 mouse = GLUtils.getMousePos();
        V3 scale = new V3(1, 1, 1).divide(context.getAbsoluteScale());

        if (Mouse.isButtonDown(0) && !pressed) {
            pressed = true;
            pressMousePos = mouse;
            pressOffset = context.getPos();
        } else if (!Mouse.isButtonDown(0) && pressed) {
            pressed = false;
        }

        if (pressed) {
            V3 offset = mouse.subtract(pressMousePos)
                    .multiply(scale)
                    .multiply(context.getScale())
                    .add(pressOffset);
            offset = offset.setX(Math.max(Math.min(offset.getX(), maxPos.getX()), minPos.getX()));
            offset = offset.setY(Math.max(Math.min(offset.getY(), maxPos.getY()), minPos.getY()));
            context.setPos(offset);
        }
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {
        updateMove();
        super.render(partialTicks, mouseX, mouseY);
    }

    public void setNodes(List<Node<T>> nodes) {
        context.clearChildren();
        connections.clear();

        Map<String, AbstractElement<?>> elements = new HashMap<>();
        for (Node<T> node : nodes) {
            AbstractElement<?> element = nodeFactory.apply(node.getData())
                    .setId(node.getId())
                    .setPos(node.getPos())
                    .setSize(node.getSize())
                    .setRotation(node.getRotation())
                    .setOriginAndAlign(Relative.CENTER);
            elements.put(node.getId(), element);
        }

        context.addChild(elements.values().toArray(new AbstractElement<?>[0]));

        for (Node<T> node : nodes) {
            AbstractElement<?> child = elements.get(node.getId());
            if (node.getParents() == null) {
                continue;
            }
            for (String parentId : node.getParents()) {
                AbstractElement<?> connected = elements.get(parentId);
                if (connected != null) {
                    connections.add(new Connection(connected, child));
                }
            }
        }

        updateBounds();
    }

    private void renderConnections() {
        for (Connection connection : connections) {
            lineRenderer.accept(connection.parent, connection.child);
        }
    }

    public V3 getNodeCenter(AbstractElement<?> element) {
        return element.getPos()
                .add(context.getSize().multiply(element.getAlign()))
                .add(element.getOffset())
                .subtract(element.getSize().multiply(element.getOrigin()))
                .add(element.getSize().multiply(Relative.CENTER));
    }

    private void renderLine(AbstractElement<?> parent, AbstractElement<?> child) {
        V3 start = getNodeCenter(parent);
        V3 end = getNodeCenter(child);
        V3 vector = end.subtract(start);
        double length = vector.getLength();
        if (length <= 0) return;

        int count = (int) length;
        if (count == 0) return;
        V3 step = vector.divide(count);
        double segmentSize = 3;

        Color color = Palette.GREY_MIDDLE.alpha(0.62 * getAbsoluteAlpha());

        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableTexture2D();
        color.apply();

        GlStateManager.pushMatrix();
        GlStateManager.translate(start.getX(), start.getY(), 0);

        Tessellator tessellator = Enginex.getTessellator();
        BufferBuilder buffer = tessellator.getBufferBuilder();

        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
        for (int i = 0; i < count; i++) {
            double x = step.getX() * i;
            double y = step.getY() * i;

            buffer.pos(x - segmentSize, y + segmentSize, 0).endVertex();
            buffer.pos(x + segmentSize, y + segmentSize, 0).endVertex();
            buffer.pos(x + segmentSize, y - segmentSize, 0).endVertex();
            buffer.pos(x - segmentSize, y - segmentSize, 0).endVertex();
        }
        tessellator.draw();

        GlStateManager.popMatrix();
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.color(1, 1, 1, 1);
    }

    private static class Connection {

        private final AbstractElement<?> parent;
        private final AbstractElement<?> child;

        private Connection(AbstractElement<?> parent, AbstractElement<?> child) {
            this.parent = parent;
            this.child = child;
        }

    }

}
