package dev.matswuuu.simulator.element.tree;

import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.mask.Mask;
import gg.cristalix.enginex.event.input.MouseWheelEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.util.GLUtils;
import lombok.Setter;
import org.lwjgl.input.Mouse;

import java.util.List;
import java.util.function.Function;

public class DraggableContainer<T> extends Mask {

    private final Container context;

    @Setter
    private Function<T, AbstractElement<?>> nodeFactory = o -> new Container();
    @Setter
    private double minScale = 0.1;
    @Setter
    private double maxScale = 1.4;

    private V3 minPos;
    private V3 maxPos;
    private V3 pressOffset = new V3();
    private V3 pressMousePos = new V3();
    private boolean pressed;

    public DraggableContainer() {
        this.context = new Container()
                .setOriginAndAlign(Relative.CENTER);
        super.addChild(context);

        registerEvent(MouseWheelEvent.class, event -> {
            if (pressed) return;
            double scale = getScale().getX();
            scale += event.getDWheel() / 1200d;
            scale = Math.min(Math.max(scale, minScale), maxScale);
            context.setScale(new V3(scale, scale, scale));
        });
    }

    @Override
    public Mask setSize(V3 size) {
        context.setSize(size);
        return super.setSize(size);
    }

    @Override
    public Mask addChild(AbstractElement<?>... elements) {
        context.addChild(elements);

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

        double scaleFactor = 1 / getScale().getX();
        this.maxPos = new V3(minX, minY, 0).multiply(scaleFactor).add(-50, -50, 0).multiply(-1);
        this.minPos = new V3(maxX, maxY, 0).multiply(scaleFactor).add(50, 50, 0).multiply(-1);

        return this;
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

    }

}
