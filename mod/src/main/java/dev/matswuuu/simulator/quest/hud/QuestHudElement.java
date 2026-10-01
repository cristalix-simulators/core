package dev.matswuuu.simulator.quest.hud;

import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.val;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * One quest card: title, collapse and unpin controls, and the requirement rows.
 *
 * <p>Collapsing hides the rows via {@code setEnabled(false)}, which also stops the parent layout from
 * rescaling them — the behaviour copied from beeswarm, and the reason collapse and unpin are both
 * just an enabled flag.
 */
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class QuestHudElement extends VerticalLayout {

    private static final String COLLAPSE_GLYPH = "\uE0DB";
    private static final String EXPAND_GLYPH = "\uE40D";
    private static final String UNPIN_GLYPH = "\uE0EC";
    private static final String COLLAPSE_TOOLTIP = "Скрыть требования";
    private static final String EXPAND_TOOLTIP = "Показать требования";
    private static final String UNPIN_TOOLTIP = "Открепить задание";

    List<QuestHudRequirementElement> requirementElements;

    Text stateText;
    VerticalLayout requirementLayout;

    public QuestHudElement(String questId,
                           String displayName,
                           Consumer<String> onTogglePin,
                           Consumer<String> onToggleCollapse) {
        this.requirementElements = new ArrayList<>();

        val titleText = new Text(displayName)
                .setClientAutoSkip(QuestHudRequirementElement.WIDTH)
                .setOriginAndAlign(Relative.LEFT);

        this.stateText = new Text(COLLAPSE_GLYPH)
                .setTooltip(COLLAPSE_TOOLTIP)
                .setOriginAndAlign(Relative.RIGHT);
        stateText.registerEvent(MouseLeftClickEvent.class, event -> onToggleCollapse.accept(questId));

        // One-arg setTooltip on purpose: the two-arg overload's boolean is isTooltipChatScreenOnly,
        // so passing true hides the tooltip everywhere except while the chat screen is open.
        val unpinText = new Text(UNPIN_GLYPH)
                .setTooltip(UNPIN_TOOLTIP)
                .setOriginAndAlign(Relative.RIGHT);
        unpinText.registerEvent(MouseLeftClickEvent.class, event -> onTogglePin.accept(questId));

        val rightLayout = new HorizontalLayout()
                .setSpacing(8)
                .setOriginAndAlign(Relative.RIGHT)
                .addChild(stateText, unpinText);
        val textContainer = new Container()
                .setSize(new V3(QuestHudRequirementElement.WIDTH, 16))
                .addChild(titleText, rightLayout);

        this.requirementLayout = new VerticalLayout()
                .setSpacing(10);

        setInset(14);
        setSpacing(14);
        setCarveSize(2);
        setColor(Palette.BLACK_62);
        addChild(textContainer, requirementLayout);
    }

    /**
     * Refreshes the rows. The server emits requirements sorted by id, so an unchanged count means
     * the same requirements in the same order and the rows can be updated in place — which preserves
     * element identity and lets ProgressBar animate. A changed count means the quest's requirements
     * changed and the rows have to be rebuilt.
     */
    public void update(List<QuestHudPayload.Requirement> requirements) {
        List<QuestHudPayload.Requirement> rows = requirements == null
                ? Collections.<QuestHudPayload.Requirement>emptyList() : requirements;
        if (needsRebuild(requirementElements.size(), rows.size())) {
            rebuild(rows);
            return;
        }
        for (int index = 0; index < rows.size(); index++) {
            requirementElements.get(index).update(rows.get(index));
        }
    }

    static boolean needsRebuild(int currentRows, int incomingRows) {
        return currentRows != incomingRows;
    }

    private void rebuild(List<QuestHudPayload.Requirement> requirements) {
        requirementLayout.clearChildren();
        requirementElements.clear();
        for (QuestHudPayload.Requirement requirement : requirements) {
            val element = new QuestHudRequirementElement(requirement);
            requirementElements.add(element);
            requirementLayout.addChild(element);
        }
    }

    public void setPinned(boolean pinned) {
        setEnabled(pinned);
    }

    public void setCollapsed(boolean collapsed) {
        stateText.setValue(collapsed ? EXPAND_GLYPH : COLLAPSE_GLYPH)
                .setTooltip(collapsed ? EXPAND_TOOLTIP : COLLAPSE_TOOLTIP);
        requirementLayout.setEnabled(!collapsed);
    }
}
