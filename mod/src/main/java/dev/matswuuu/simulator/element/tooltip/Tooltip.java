package dev.matswuuu.simulator.element.tooltip;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.game.GameObject;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.MinecraftColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.NineSlice;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.AbstractLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.PostOverlay;
import gg.cristalix.enginex.render.tooltip.AbstractTooltip;
import gg.cristalix.enginex.render.tooltip.textured.TexturedTooltip;
import gg.cristalix.enginex.render.tooltip.textured.data.TexturedTooltipData;
import gg.cristalix.enginex.render.tooltip.textured.data.TooltipStyle;
import gg.cristalix.enginex.render.util.GLUtils;

import java.util.Collections;
import java.util.List;

public class Tooltip extends AbstractTooltip<VerticalLayout> {

    private static final V3 MIN_SIZE = new V3(300, 0);
    public static final Tooltip INSTANCE = new Tooltip();

    static {
        PostOverlay.add(INSTANCE.getElement());
    }

    private final Text nameText;
    private final CarvedRectangle nameCarved;
    private final VerticalLayout characteristicsLayout;

    private final AbstractLayout<?> layout;
    private final Text descriptionText;

    public Tooltip() {
        super(new VerticalLayout());

        nameText = new Text()
                .setScale(1.16)
                .setFont(Font.MINECRAFT_FIVE)
                .setPos(new V3(14, 14))
                .setOriginAndAlign(Relative.TOP_LEFT);
        nameCarved = new CarvedRectangle()
                .setCarveCorners(true, true, false, false)
                .setColor(Palette.GREY_MIDDLE)
                .addChild(nameText);
        characteristicsLayout = new VerticalLayout()
                .setSpacing(8);
        descriptionText = new Text()
                .setColor(MinecraftColor.MINECRAFT_7);

        layout = new VerticalLayout()
                .setSpacing(14)
                .setInset(14)
                .addChild(characteristicsLayout, descriptionText);

        element.setShadowSize(36)
                .setColor(Palette.GREY_DARK)
                .setEnabled(false)
                .addChild(nameCarved, layout);
    }

    public static void update(String displayName,
                              List<String> lore,
                              String description) {
        INSTANCE.setData(displayName, lore, description);
        INSTANCE.updateTooltipPosition(GLUtils.getMousePos());
    }

    public static void update(GameObject gameObject) {
        update(gameObject.getDisplayName(), gameObject.getExtraDescription(), gameObject.getDescription());
    }

    public static void add(AbstractElement<?> element, Runnable onRender) {
        element.setInteractive(true);
        element.registerEvent(PreRenderEvent.class, event -> {
            if (element.isHover()) {
                onRender.run();
            }
        });
    }

    private void setData(String displayName,
                        List<String> lore,
                        String description) {
        nameText.setValue(displayName);

        characteristicsLayout.clearChildren();
        for (String characteristic : lore) {
            Text text = new Text(characteristic);
            characteristicsLayout.addChild(text);
        }
        characteristicsLayout.setEnabled(characteristicsLayout.getChildCount() > 0);
        descriptionText.setValue(description);
        descriptionText.setEnabled(description != null && !description.isEmpty());

        resize();
    }

    private void resize() {
        descriptionText.setAutoSkip(1);
        double x = Math.max(nameText.getSize().getX(), layout.getSize().getX());
        x = Math.max(x, MIN_SIZE.getX());
        nameCarved.setSize(new V3(x + 28, nameText.getSize().getY() + 28));
        descriptionText.setAutoSkip(x);
    }

}
