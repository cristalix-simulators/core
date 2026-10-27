package dev.matswuuu.simulator.element.tree;

import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.easing.EasingFunc;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.mask.Mask;
import gg.cristalix.enginex.manager.InteractionManager;
import gg.cristalix.enginex.event.input.MouseWheelEvent;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.util.GLUtils;
import lombok.Setter;
import org.lwjgl.input.Mouse;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The plane a graph lives in: a stencil-clipped viewport the player pans by dragging and
 * zooms with the wheel, holding the panned and zoomed {@code context} container the node
 * elements are built into. It moves the camera and keeps the pan limits, nothing else.
 *
 * <p><b>Never size {@code context}.</b> A node element's {@link AbstractElement#getPos()}
 * <b>is</b> its centre, and every decoration layer reads it that way: the link pass
 * registered through {@link #setLinkPass(Consumer)} emits raw graph coordinates, and the
 * background's halos and grid mask place themselves off the same {@code getPos()}. That
 * only works because {@code context} is unsized — the engine's {@code parentSize * align}
 * term of the placement formula is then zero — and because {@link #setNodes} gives every
 * node element a {@link Relative#CENTER} origin. Sizing {@code context} would make the
 * engine shift the node elements by the align term while the link, halo and mask layers
 * stayed put, silently detaching the decorations from the nodes.
 *
 * <p>The graph draws its own links now, so do not add a line renderer back here.
 */
public class DraggableContainer<T> extends Mask {

    private static final double FOCUS_DURATION = 0.25;

    private final Container context;
    private final List<Connection> connections = new ArrayList<>();

    @Setter
    private Function<T, AbstractElement<?>> nodeFactory = o -> new Container();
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

        // The container fills the whole screen and would otherwise outrank every sibling
        // (and the screen's own children, such as the tutorial button) in hover
        // arbitration, swallowing their hover and clicks. Step back in the hierarchy so it
        // only takes hover when nothing more specific is under the cursor.
        setHierarchyDepthBonus(-2);

        registerEvent(MouseWheelEvent.class, event -> {
            if (pressed) return;
            double scale = context.getScale().getX();
            scale += event.getDWheel() / 1200d;
            scale = Math.min(Math.max(scale, minScale), maxScale);
            context.setScale(new V3(scale, scale, scale));
        });
    }

    public V3 getContextPos() {
        return context.getPos();
    }

    public V3 getContextScale() {
        return context.getScale();
    }

    /**
     * Registers {@code pass} as a draw pass that runs <b>inside the panned
     * {@code context}</b>: on the {@link PreRenderEvent} of {@code context}, so it is
     * emitted with the camera matrix already pushed <b>and</b> inside this mask's stencil.
     * The pass is handed the absolute alpha of the element it draws into, so it does not
     * have to reach up the parent chain for it.
     *
     * <p>Both halves of that placement are load bearing, and the pass cannot recover
     * either by itself. The engine's {@code transformAndRender} runs {@code preRender}
     * (where the event is fired) <b>before</b> {@code render} (where {@code AbstractMask}
     * opens the stencil) and only then transforms the children, so the very same event
     * registered on {@code this} fires before the stencil and before the camera — which
     * is why the link pass must not be registered here. Vertices the pass emits are
     * therefore raw graph coordinates, which is exactly what a node element's
     * {@link AbstractElement#getPos()} is; the engine wraps them in the camera and the
     * clip. See the class javadoc for why {@code getPos()} is the node centre.
     *
     * <p>The engine's {@code registerEvent} <b>adds</b> to a set of consumers, so calling
     * this twice registers two passes that both run, in registration order. Call it once:
     * there is only one place a decoration pass can live, so a second one has no way to be
     * ordered against the first.
     */
    public void setLinkPass(Consumer<Double> pass) {
        context.registerEvent(PreRenderEvent.class, event -> pass.accept(context.getAbsoluteAlpha()));
    }

    /**
     * The node elements as an unmodifiable <b>view</b> of the live child list of the
     * panned context, not a copy: do not mutate it, and do not expect a snapshot either,
     * it changes as the graph changes. Use it within the frame it was asked for — a
     * retained view goes stale, because {@link #setNodes} clears and rebuilds the child
     * list rather than editing it in place. Copy it if the elements must outlive the
     * call.
     */
    public List<AbstractElement<?>> getNodeElements() {
        return context.getChildren();
    }

    /**
     * Moves the camera so {@code node} sits in the middle of the viewport, zooming to
     * {@code targetScale} on the way. The target is clamped into the same pan limits as
     * dragging, so an edge node may land off-centre instead of centred.
     *
     * <p>The anchor is the node's own {@link AbstractElement#getPos()}, which is its
     * centre for the reason the class javadoc gives: the same point the link and halo
     * layers draw against, so the camera lands on the node rather than near it.
     */
    public void focusOn(AbstractElement<?> node, double targetScale) {
        double scale = Math.min(Math.max(targetScale, minScale), maxScale);
        V3 anchor = node.getPos();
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

    /**
     * The container itself is a full-screen surface for panning and zooming; it must never
     * consume a click that a more specific child (a graph node) or a sibling (the tutorial
     * button, the quest list) is entitled to. Children are still asked first, so node clicks
     * keep working; the container level just stops claiming everything else.
     */
    @Override
    public boolean mouseClick(InteractionManager interactionManager, int mouse) {
        for (AbstractElement<?> child : getChildren()) {
            if (child.mouseClick(interactionManager, mouse)) {
                return true;
            }
        }
        return false;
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
        if (!isHover) return;
        if (Enginex.getCurrentModal() != null) return;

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

    /**
     * The connections of the loaded graph, in parent-to-child order. The endpoints are
     * elements, not coordinates: the consumer decides how to draw between them, and a
     * decoration pass registered through {@link #setLinkPass(Consumer)} is the place to
     * draw, because it is the only one that carries the camera and the clip.
     */
    public List<Connection> getConnections() {
        return Collections.unmodifiableList(connections);
    }

    /** Exposed so a batch renderer can draw every connection in one pass. */
    public static class Connection {

        private final AbstractElement<?> parent;
        private final AbstractElement<?> child;

        private Connection(AbstractElement<?> parent, AbstractElement<?> child) {
            this.parent = parent;
            this.child = child;
        }

        public AbstractElement<?> getParent() {
            return parent;
        }

        public AbstractElement<?> getChild() {
            return child;
        }

    }

}
