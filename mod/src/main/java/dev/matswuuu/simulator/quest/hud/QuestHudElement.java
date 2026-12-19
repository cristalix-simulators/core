package dev.matswuuu.simulator.quest.hud;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public class QuestHudElement extends VerticalLayout {

    private static final String COLLAPSE_GLYPH = "\uE0DB";
    private static final String EXPAND_GLYPH = "\uE40D";
    private static final String UNPIN_GLYPH = "\uE0EC";
    private static final String COLLAPSE_TOOLTIP = SimulatorI18n.of(SimulatorI18n.QUEST_TOOLTIP_COLLAPSE);
    private static final String EXPAND_TOOLTIP = SimulatorI18n.of(SimulatorI18n.QUEST_TOOLTIP_EXPAND);
    private static final String UNPIN_TOOLTIP = SimulatorI18n.of(SimulatorI18n.QUEST_TOOLTIP_UNPIN);

    private final List<QuestHudRequirementElement> requirementElements;

    private final Text titleText;
    private final Text stateText;
    private final VerticalLayout requirementLayout;

    public QuestHudElement(String questId,
                           String displayName,
                           Consumer<String> onTogglePin,
                           Consumer<String> onToggleCollapse) {
        this.requirementElements = new ArrayList<>();

        this.titleText = new Text(text(displayName))
                .setFont(Font.MINECRAFT_FIVE)
                .setClientAutoSkip(QuestHudRequirementElement.TEXT_AUTO_SKIP)
                .setOriginAndAlign(Relative.LEFT);

        this.stateText = new Text(COLLAPSE_GLYPH)
                .setTooltip(COLLAPSE_TOOLTIP)
                .setOriginAndAlign(Relative.RIGHT);
        stateText.registerEvent(MouseLeftClickEvent.class, event -> onToggleCollapse.accept(questId));

        // One-arg setTooltip on purpose: the two-arg overload's boolean is isTooltipChatScreenOnly,
        // so passing true hides the tooltip everywhere except while the chat screen is open.
        Text unpinText = new Text(UNPIN_GLYPH)
                .setTooltip(UNPIN_TOOLTIP)
                .setOriginAndAlign(Relative.RIGHT);
        unpinText.registerEvent(MouseLeftClickEvent.class, event -> onTogglePin.accept(questId));

        HorizontalLayout rightLayout = new HorizontalLayout()
                .setSpacing(8)
                .setOriginAndAlign(Relative.RIGHT)
                .addChild(stateText, unpinText);
        Container textContainer = new Container()
                .setSize(new V3(QuestHudRequirementElement.WIDTH, 16))
                .addChild(titleText, rightLayout);

        this.requirementLayout = new VerticalLayout()
                .setSpacing(10);

        setInset(14);
        setSpacing(14);
        setCarveSize(2);
        setColor(AbstractMenu.SURFACE_DIM);
        addChild(textContainer, requirementLayout);
    }

    private static String text(String value) {
        return value == null ? "" : value;
    }

    public void update(List<QuestHudPayload.Requirement> requirements) {
        List<QuestHudPayload.Requirement> rows = requirements == null
                ? Collections.<QuestHudPayload.Requirement>emptyList() : requirements;
        if (needsRebuild(requirementElements.size(), rows.size())) {
            rebuild(rows);
            return;
        }
        for (int index = 0; index < rows.size(); index++) {
            QuestHudPayload.Requirement row = rows.get(index);
            QuestHudRequirementElement element = requirementElements.get(index);
            element.update(row);
        }
    }

    static boolean needsRebuild(int currentRows, int incomingRows) {
        return currentRows != incomingRows;
    }

    static String stateGlyph(boolean collapsed) {
        return collapsed ? EXPAND_GLYPH : COLLAPSE_GLYPH;
    }

    static String stateTooltip(boolean collapsed) {
        return collapsed ? EXPAND_TOOLTIP : COLLAPSE_TOOLTIP;
    }

    private void rebuild(List<QuestHudPayload.Requirement> requirements) {
        requirementLayout.clearChildren();
        requirementElements.clear();
        for (QuestHudPayload.Requirement requirement : requirements) {
            QuestHudRequirementElement element = new QuestHudRequirementElement(requirement);
            requirementElements.add(element);
            requirementLayout.addChild(element);
        }
    }

    public void setDisplayName(String displayName) {
        titleText.setValue(text(displayName));
    }

    public void setPinned(boolean pinned) {
        setEnabled(pinned);
    }

    public void setCollapsed(boolean collapsed) {
        stateText.setValue(stateGlyph(collapsed))
                .setTooltip(stateTooltip(collapsed));
        requirementLayout.setEnabled(!collapsed);
    }
}
