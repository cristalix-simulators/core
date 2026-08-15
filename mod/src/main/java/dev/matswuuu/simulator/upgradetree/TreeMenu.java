package dev.matswuuu.simulator.upgradetree;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.tree.DraggableContainer;
import dev.matswuuu.simulator.element.tree.Node;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.xdark.clientapi.game.Minecraft;
import dev.xdark.clientapi.gui.Screen;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.screen.AbstractGuiScreen;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TreeMenu extends AbstractGuiScreen {

    private final TreeData data;
    private final DraggableContainer<UpgradeTreeNode> tree;

    private Text counter;
    private Button resetButton;

    private double lineOffset;
    private double animationHeight;

    public TreeMenu(TreeData data) {
        this.data = data;

        tree = new DraggableContainer<>();
        tree.setNodeFactory(node -> data.getElementById(node.getId()));
        tree.setLineRenderer((parent, child) -> renderUpgradeLine((UpgradeElement) parent, (UpgradeElement) child));
        tree.setContextScale(0.8);
        tree.setSize(getSize());
        addChild(tree);
        tree.setNodes(buildNodes());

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

    private List<Node<UpgradeTreeNode>> buildNodes() {
        Map<String, List<String>> childrenMap = new HashMap<>();
        for (UpgradeTreeNode node : data.getNodes()) {
            if (node.getParents() == null) {
                continue;
            }
            for (String parentId : node.getParents()) {
                childrenMap.computeIfAbsent(parentId, k -> new ArrayList<>()).add(node.getId());
            }
        }

        List<Node<UpgradeTreeNode>> nodes = new ArrayList<>();
        for (UpgradeTreeNode node : data.getNodes()) {
            Node<UpgradeTreeNode> treeNode = new Node<>();
            treeNode.setId(node.getId());
            treeNode.setData(node);
            treeNode.setPos(MessageUtils.from(node.getPos()));
            treeNode.setSize(MessageUtils.from(node.getSize()));
            treeNode.setChildren(childrenMap.getOrDefault(node.getId(), Collections.emptyList()));
            nodes.add(treeNode);
        }
        return nodes;
    }

    private void renderUpgradeLine(UpgradeElement parent, UpgradeElement child) {
        V3 start = tree.getNodeCenter(parent);
        V3 end = tree.getNodeCenter(child);
        V3 vector = end.subtract(start);
        int count = (int) (vector.getLength() / (child.isUpgraded() ? 12 : 15.0d));
        if (count <= 0) {
            return;
        }
        V3 step = vector.divide(count);
        double segmentSize = 3;

        double alpha = tree.getAbsoluteAlpha();
        Color color;
        if (data.isColoredLines()) {
            if (child.isUpgraded() && parent.isUpgraded()) {
                color = parent.getColorBase().alpha(alpha);
            } else if (child.isCanUpgrade()) {
                color = parent.getColorBase().alpha(0.62 * alpha);
            } else {
                color = Palette.GREY_DARK.alpha(alpha);
            }
        } else {
            if (child.isUpgraded() && parent.isUpgraded()) {
                color = Palette.GREY_MIDDLE.alpha(alpha);
            } else {
                color = Palette.GREY_DARK.alpha(alpha);
            }
        }

        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableTexture2D();
        color.apply();

        GlStateManager.pushMatrix();
        GlStateManager.translate(start.getX(), start.getY(), 0);
        if (parent.isUpgraded() && !child.isUpgraded()) {
            GlStateManager.translate(step.getX() * lineOffset, step.getY() * lineOffset, 0);
        }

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

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {
        lineOffset -= 0.02 * Enginex.getPartialTicks();
        if (lineOffset <= 0) {
            lineOffset++;
        }
        super.render(partialTicks, mouseX, mouseY);
        drawBackground(partialTicks);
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

        V3 contextOrigin = getSize().multiply(Relative.CENTER).add(tree.getContextPos());
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
        for (AbstractElement<?> element : data.getElements()) {
            V3 center = contextOrigin
                    .add(element.getPos().clone().multiply(tree.getContextScale()))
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
        GlStateManager.translate(tree.getContextPos().getX() % space, tree.getContextPos().getY() % space, 0);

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

    @Override
    public void resize(Screen screen, Minecraft mc, int w, int h) {
        super.resize(screen, mc, w, h);
        if (tree == null) {
            return;
        }
        tree.setSize(getSize());
    }

    @Override
    public void keyTyped(Screen screen, char c, int code) {
        if (code == Keyboard.KEY_ESCAPE) {
            close();
        } else {
            super.keyTyped(screen, c, code);
        }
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

    public void updateState(UpgradeTreePayload payload) {
        data.updateState(payload);
        updateCounter();
        updateResetButton();
    }

    private void reset() {
        MessageService.get().sendJson(UpgradeTreePayload.RESET_REQUEST_CHANNEL, new UpgradeTreePayload());
    }

    private void updateCounter() {
        counter.setValue("Открыто " + data.countUpgraded() + " из " + data.getElementsCount());
    }

    private void updateResetButton() {
        resetButton.setEnabled(data.isResetButtonEnabled());
        resetButton.setActive(data.isResetButtonActive());
    }

}
