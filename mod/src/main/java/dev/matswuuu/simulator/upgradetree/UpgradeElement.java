package dev.matswuuu.simulator.upgradetree;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.util.MessageUtils;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class UpgradeElement extends CarvedRectangle {

    private final String elementId;
    @Getter
    private final Color colorBase;
    private final boolean anyParentUpgrade;
    private final boolean coloredLines;
    @Getter
    private boolean isUpgraded;
    @Getter
    private boolean isCanUpgrade;
    private long lastClickMillis;
    private final List<String> parentsId = new ArrayList<>();
    private final List<UpgradeElement> parents = new ArrayList<>();
    private final List<UpgradeElement> children = new ArrayList<>();

    public UpgradeElement(UpgradeTreeNode node, boolean coloredLines) {
        this.elementId = node.getId();
        this.coloredLines = coloredLines;
        V3 size = MessageUtils.from(node.getSize());

        this.anyParentUpgrade = node.isAnyParentUpgrade();
        this.isUpgraded = node.isUpgraded();
        this.colorBase = new Color(node.getColor());
        if (node.getParents() != null) {
            parentsId.addAll(node.getParents());
        }

        CompoundDisplay icon = new CompoundDisplay()
                .setSize(size.multiply(0.65))
                .setOriginAndAlign(Relative.CENTER)
                .setInteractive(false)
                .apply(node.getDisplay());
        addChild(icon);

        setOriginAndAlign(Relative.CENTER);
        setSize(size);
        setCarveSize(size.getX() / 10);
        setPos(MessageUtils.from(node.getPos()));
        setTooltip(node.getDescription());

        registerEvent(MouseLeftClickEvent.class, event -> onClick());
        updateColor();
    }

    private void onClick() {
        long currentMillis = System.currentTimeMillis();
        if (currentMillis - lastClickMillis < 500) {
            return;
        }
        lastClickMillis = currentMillis;

        if (isUpgraded || !isCanUpgrade) {
            return;
        }
        MessageService.get().sendJson(
                UpgradeTreePayload.UPGRADE_REQUEST_CHANNEL,
                new UpgradeTreePayload(elementId)
        );
    }

    void updateParentsFromMap(Map<String, UpgradeElement> elements) {
        parents.clear();
        for (String id : parentsId) {
            UpgradeElement parent = elements.get(id);
            if (parent == null) {
                continue;
            }
            parents.add(parent);
            parent.children.add(this);
        }
        updateStatus();
    }

    public void setUpgraded(boolean upgraded) {
        this.isUpgraded = upgraded;
        updateStatus();
        for (UpgradeElement child : children) {
            child.updateStatus();
        }
    }

    public void updateStatus() {
        if (anyParentUpgrade) {
            isCanUpgrade = false;
            for (UpgradeElement parent : parents) {
                if (parent.isUpgraded) {
                    isCanUpgrade = true;
                    break;
                }
            }
        } else {
            isCanUpgrade = true;
            for (UpgradeElement parent : parents) {
                if (!parent.isUpgraded) {
                    isCanUpgrade = false;
                    break;
                }
            }
        }
        updateColor();
    }

    public void updateColor() {
        double alpha = isUpgraded ? 0.86 : (isCanUpgrade ? 0.62 : 0.28);
        setColor(colorBase.clone().setAlpha(alpha));
    }

}