package dev.matswuuu.simulator.upgradetree;

import dev.matswuuu.message.MessageService;
import dev.xdark.clientapi.gui.Screen;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.screen.AbstractGuiScreen;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.event.input.MouseWheelEvent;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.util.GLUtils;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

public class TreeMenu extends AbstractGuiScreen {

    private final TreeData data;
    private final Container context;
    private final Text counter;
    private final Button resetButton;

    private V3 minPos, maxPos;
    private V3 pressOffset = new V3();
    private V3 pressMousePos = new V3();
    private boolean isPressed;

    private double lineOffset;
    private double animationHeight;

    public TreeMenu(TreeData data) {
        this.data = data;

        context = new Container();
        context.setOriginAndAlign(Relative.CENTER);
        context.setScale(new V3(0.8, 0.8, 0.8));
        addChild(context);
        context.addChild(data.getElements());
        updateTreeSize();

        context.registerEvent(PreRenderEvent.class, event -> {
            lineOffset -= 0.02 * Enginex.getPartialTicks();
            if (lineOffset <= 0) {
                lineOffset++;
            }
            for (AbstractElement<?> element : data.getElements()) {
                ((UpgradeElement) element).renderParentLines(lineOffset);
            }
        });

        registerEvent(MouseWheelEvent.class, event -> {
            if (isPressed) {
                return;
            }
            double scale = context.getScale().getX();
            scale += event.getDWheel() / 1200d;
            scale = Math.min(Math.max(scale, 0.4), 1.2);
            context.setScale(new V3(scale, scale, scale));
        });

        double sideBarWidth = 400;

        VerticalLayout sideLayout = new VerticalLayout()
                .setSpacing(14)
                .setPos(new V3(-16, -16))
                .setOriginAndAlign(Relative.BOTTOM_RIGHT);
        addChild(sideLayout);

        VerticalLayout descriptionLayout = new VerticalLayout()
                .setInset(14)
                .setSpacing(24)
                .setColor(Palette.GREY_MIDDLE.alpha(0.62));
        sideLayout.addChild(descriptionLayout);

        Text description = new Text(data.getDescription())
                .setAutoSkip(sideBarWidth - 28);
        descriptionLayout.addChild(description);

        counter = new Text()
                .setAutoSkip(sideBarWidth - 28);
        descriptionLayout.addChild(counter);
        updateCounter();

        resetButton = new Button("\uE0F1 Сбросить")
                .setSize(new V3(sideBarWidth, 38))
                .setColor(Palette.BLUE);
        sideLayout.addChild(resetButton);
        resetButton.registerEvent(MouseLeftClickEvent.class, event -> reset());
        updateResetButton();

        Button exitButton = new Button("\uE416 Закрыть")
                .setSize(new V3(sideBarWidth, 38))
                .setColor(Palette.RED);
        sideLayout.addChild(exitButton);
        exitButton.registerEvent(MouseLeftClickEvent.class, event -> close());
    }

    private void reset() {
        MessageService.get().sendJson(UpgradeTreePayload.RESET_REQUEST_CHANNEL, new UpgradeTreePayload());
    }

    public void updateState(UpgradeTreePayload payload) {
        data.updateState(payload);
        updateCounter();
        updateResetButton();
    }

    private void updateCounter() {
        counter.setValue("Открыто " + data.countUpgraded() + " из " + data.getElementsCount());
    }

    private void updateResetButton() {
        resetButton.setEnabled(data.isResetButtonEnabled());
        resetButton.setActive(data.isResetButtonActive());
    }

    @Override
    public void open() {
        if (Animation.hasAnimation(this, "play")) {
            return;
        }
        super.open();
        setAlpha(0.05);
        Animation.play(this, "play", 0.4, (element, progress) -> setAlpha(0.05 + 0.95 * progress));
    }

    @Override
    public void close() {
        if (Animation.hasAnimation(this, "play")) {
            return;
        }
        super.close();
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {
        updateMove();
        super.render(partialTicks, mouseX, mouseY);
        drawBackground(partialTicks);
    }

    @Override
    public void keyTyped(Screen screen, char c, int code) {
        if (code == Keyboard.KEY_ESCAPE) {
            close();
        } else {
            super.keyTyped(screen, c, code);
        }
    }

    private void updateTreeSize() {
        double minX = -150, minY = -150, maxX = 150, maxY = 150;
        for (AbstractElement<?> element : data.getElements()) {
            V3 pos = element.getPos();
            minX = Math.min(pos.getX(), minX);
            minY = Math.min(pos.getY(), minY);
            maxX = Math.max(pos.getX(), maxX);
            maxY = Math.max(pos.getY(), maxY);
        }

        double scaleFactor = 1 / context.getScale().getX();
        V3 min = new V3(minX, minY, 0).multiply(scaleFactor).add(-50, -50, 0);
        V3 max = new V3(maxX, maxY, 0).multiply(scaleFactor).add(50, 50, 0);

        minPos = max.multiply(-1);
        maxPos = min.multiply(-1);
    }

    private void updateMove() {
        V3 mouse = GLUtils.getMousePos();
        V3 scale = new V3(1, 1, 1).divide(context.getAbsoluteScale());

        if (Mouse.isButtonDown(0) && !isPressed) {
            isPressed = true;
            pressMousePos = mouse.clone();
            pressOffset = context.getPos().clone();
        } else if (!Mouse.isButtonDown(0) && isPressed) {
            isPressed = false;
        }

        if (isPressed) {
            V3 offset = mouse.subtract(pressMousePos)
                    .multiply(scale)
                    .multiply(context.getScale())
                    .add(pressOffset);
            offset = offset.setX(Math.max(Math.min(offset.getX(), maxPos.getX()), minPos.getX()));
            offset = offset.setY(Math.max(Math.min(offset.getY(), maxPos.getY()), minPos.getY()));
            context.setPos(offset);
        }
    }

    private void drawBackground(double partialTicks) {
        double width = getSize().getX();
        double height = getSize().getY();

        double space = 50;
        double doubleSpace = space * 2;
        double pointsX = width / space + 1;
        double pointsY = height / space + 1;
        double dotSize = 4;

        animationHeight -= 0.01 * partialTicks;
        if (animationHeight <= 0) {
            animationHeight = 1;
        }
        double animationHeightPixels = animationHeight * height;

        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableTexture2D();

        Tessellator tessellator = Enginex.getTessellator();
        BufferBuilder buffer = tessellator.getBufferBuilder();

        GlStateManager.enableStencil();
        GlStateManager.stencilMask(0xFF);
        GlStateManager.clearStencil(0);
        GlStateManager.clear(GL11.GL_STENCIL_BUFFER_BIT);
        GlStateManager.stencilFunc(GL11.GL_ALWAYS, 1, 0xFFFFFFFF);
        GlStateManager.stencilOp(GL11.GL_REPLACE, GL11.GL_REPLACE, GL11.GL_REPLACE);
        GlStateManager.colorMask(false, false, false, false);

        Palette.WHITE.apply();

        V3 contextOrigin = getSize().multiply(context.getAlign()).add(context.getPos());
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
        for (AbstractElement<?> element : data.getElements()) {
            V3 center = contextOrigin
                    .add(element.getPos().clone().multiply(context.getScale()))
                    .subtract(80, 80, 0);
            buffer.pos(center.getX(), center.getY() + 160, 0).endVertex();
            buffer.pos(center.getX() + 160, center.getY() + 160, 0).endVertex();
            buffer.pos(center.getX() + 160, center.getY(), 0).endVertex();
            buffer.pos(center.getX(), center.getY(), 0).endVertex();
        }
        tessellator.draw();

        GlStateManager.colorMask(true, true, true, true);
        GlStateManager.stencilFunc(GL11.GL_NOTEQUAL, 1, 0xFFFFFFFF);
        GlStateManager.stencilOp(GL11.GL_KEEP, GL11.GL_KEEP, GL11.GL_KEEP);
        GlStateManager.stencilMask(0);

        Palette.GREY_MIDDLE.alpha(0.62).apply(getAbsoluteAlpha());
        GlStateManager.translate(context.getPos().getX() % space, context.getPos().getY() % space, 0);

        for (int y = -1; y <= pointsY; y++) {
            double posY = y * space;
            double distance = Math.abs(animationHeightPixels - posY);
            double scale = 2 - Math.min(distance / doubleSpace, 1);

            GlStateManager.pointSize((float) (dotSize * scale));
            buffer.begin(GL11.GL_POINTS, DefaultVertexFormats.POSITION);
            for (int x = -1; x < pointsX; x++) {
                double posX = x * space;
                buffer.pos(posX, posY, 0).endVertex();
            }
            tessellator.draw();
        }

        GlStateManager.disableStencil();
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1, 1, 1, 1);
    }

}
