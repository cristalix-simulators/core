package dev.matswuuu.simulator.element.tooltip;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.AbstractLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.PostOverlay;
import gg.cristalix.enginex.render.tooltip.AbstractTooltip;
import gg.cristalix.enginex.render.util.GLUtils;

import java.util.Collections;
import java.util.List;

public class Tooltip extends AbstractTooltip<VerticalLayout> {

    private static final V3 MIN_SIZE = new V3(300, 0);
    public static final Tooltip INSTANCE = new Tooltip();

    static {
        // This runs on whichever thread first touches the class, and PostOverlay is main-thread owned:
        // a lazy singleton over a non-volatile field, whose constructor registers a render event.
        // Element resolved here, only the add deferred, so the lambda does not depend on class
        // initialisation still being in flight on the touching thread.
        VerticalLayout element = INSTANCE.getElement();
        Enginex.getMinecraft().execute(() -> PostOverlay.add(element));
    }

    private final Text nameText;
    private final CarvedRectangle nameCarved;
    private final VerticalLayout characteristicsLayout;

    private final AbstractLayout<?> layout;
    private final Text descriptionText;

    /**
     * What {@link #lastContent} is compared against to decide whether {@link #setData} has new
     * content; null until the first update has rendered something.
     */
    private String lastContent;

    private Tooltip() {
        super(new VerticalLayout());

        this.nameText = new Text()
                .setScale(1.16)
                .setFont(Font.MINECRAFT_FIVE)
                .setPos(new V3(14, 14));
        this.nameCarved = new CarvedRectangle()
                .setCarveCorners(true, true, false, false)
                .setColor(AbstractMenu.OVERLAY_BACKGROUND)
                .addChild(nameText);
        this.characteristicsLayout = new VerticalLayout()
                .setSpacing(8);
        this.descriptionText = new Text()
                .setColor(AbstractMenu.TEXT_HINT);

        this.layout = new VerticalLayout()
                .setSpacing(14)
                .setInset(14)
                .addChild(characteristicsLayout, descriptionText);

        element.setShadowSize(36)
                .setColor(AbstractMenu.OVERLAY_BORDER)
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
        if (gameObject == null) return;

        update(gameObject.getDisplayName(), gameObject.getExtraDescription(), gameObject.getDescription());
    }

    public static void update(GameObjectDefinition<?> definition) {
        if (definition == null) return;

        update(definition.getDisplayName(), definition.getExtraDescription(), definition.getDescription());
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
        displayName = displayName == null ? "" : displayName;
        lore = lore == null ? Collections.emptyList() : lore;
        description = description == null ? "" : description;

        String content = buildContentKey(displayName, lore, description);
        if (content.equals(lastContent)) {
            return;
        }
        lastContent = content;

        nameText.setValue(displayName);

        characteristicsLayout.clearChildren();
        for (String characteristic : lore) {
            if (characteristic == null) continue;
            characteristicsLayout.addChild(new Text(characteristic));
        }
        characteristicsLayout.setEnabled(characteristicsLayout.getChildCount() > 0);
        descriptionText.setValue(description);
        descriptionText.setEnabled(description != null && !description.isEmpty());

        resize();
    }

    private void resize() {
        descriptionText.setAutoSkip(1);
        double x = Math.max(nameText.getScaledSizeX(), layout.getSize().getX());
        x = Math.max(x, MIN_SIZE.getX());
        nameCarved.setSize(new V3(x + 28, nameText.getScaledSizeY() + 28));
        descriptionText.setAutoSkip(x);
    }

    /**
     * Everything {@link #setData} renders as one string: the name, the lore lines, and the
     * description, joined so that a different split across them cannot produce the same key.
     */
    private static String buildContentKey(String displayName, List<String> lore, String description) {
        StringBuilder builder = new StringBuilder(displayName);
        if (lore != null) {
            for (String characteristic : lore) {
                builder.append(characteristic);
            }
        }
        builder.append(description);
        return builder.toString();
    }

}
