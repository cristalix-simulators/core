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
import java.util.Objects;
import java.util.function.Consumer;

/**
 * One quest card: title, collapse and unpin controls, and the requirement rows.
 *
 * <p>Collapsing hides the rows with {@code setEnabled(false)}, which also stops the parent layout from
 * rescaling them. Unpinning is the same one-liner for a different reason: a disabled card neither
 * renders nor dispatches clicks, so a quest the player unpinned cannot be clicked back from here.
 *
 * <p>The title and the row names are refreshable rather than fixed at construction. The server emits
 * the quest's display name on every snapshot, so a config rename reaches the client through
 * {@link #setDisplayName(String)} instead of going stale for the life of the card.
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

    Text titleText;
    Text stateText;
    VerticalLayout requirementLayout;

    /**
     * @param questId          id handed back to both callbacks, so the card itself holds no reference
     *                         to the service that owns it
     * @param displayName      the card title, as the server resolved it. Null renders as a blank title
     *                         rather than throwing - see {@link #text(String)}
     * @param onTogglePin      invoked with {@code questId} when the unpin control is clicked
     * @param onToggleCollapse invoked with {@code questId} when the collapse control is clicked
     * @throws NullPointerException if {@code questId}, {@code onTogglePin} or {@code onToggleCollapse}
     *                              is null. Both consumers compile fine as null and would otherwise
     *                              throw from deep inside EngineX event dispatch at click time, with
     *                              no frame of reference back to this constructor.
     */
    public QuestHudElement(String questId,
                           String displayName,
                           Consumer<String> onTogglePin,
                           Consumer<String> onToggleCollapse) {
        Objects.requireNonNull(questId, "questId");
        Objects.requireNonNull(onTogglePin, "onTogglePin");
        Objects.requireNonNull(onToggleCollapse, "onToggleCollapse");

        this.requirementElements = new ArrayList<>();

        this.titleText = new Text(text(displayName))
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
     * A null display name renders as an empty line rather than the literal {@code "null"}, because both
     * {@code Text}'s constructors and {@code setValue} substitute that word for a null argument. It is
     * cosmetic and guards no crash.
     *
     * <p>Reachable two ways: Gson only overwrites the keys the JSON actually carries, so a payload with
     * no {@code displayName} decodes as null; and {@code QuestHudProvider} puts
     * {@code QuestDefinition#getDisplayName()} into its map unconditionally while Jakarta
     * {@code @NotBlank} is declarative only and enforced nowhere in {@code plugin}, so a config row that
     * omits the name yields a null outright.
     *
     * <p>This has to stay a blank line rather than a throw. {@code snapshot} runs on the shared 20-tick
     * HUD poll and {@code HudService.updateHud} has no per-provider try/catch, so rejecting one
     * malformed config row here would abort the HUD update for every online player, every tick.
     */
    private static String text(String value) {
        return value == null ? "" : value;
    }

    /**
     * Refreshes the rows. The server emits requirements sorted by id, so an unchanged count means
     * the same requirements in the same order and the rows can be updated in place — which preserves
     * element identity and lets ProgressBar animate. A changed count means the quest's requirements
     * changed and the rows have to be rebuilt.
     *
     * <p>Names are refreshed on the in-place path too, so a requirement description edited in config
     * shows up without a rebuild — {@link QuestHudRequirementElement#update} applies the name as well as
     * the progress, so a caller cannot forget it. On the rebuild path they need no second pass: every row
     * was just constructed from the same incoming data.
     *
     * @param requirements the quest's requirements, already resolved server-side and sorted by id.
     *                     Null is read as "no requirements" rather than as an error, because
     *                     {@code QuestHudPayload} is decoded field-by-field and Gson only overwrites
     *                     the keys the JSON actually carries.
     */
    public void update(List<QuestHudPayload.Requirement> requirements) {
        List<QuestHudPayload.Requirement> rows = requirements == null
                ? Collections.<QuestHudPayload.Requirement>emptyList() : requirements;
        if (needsRebuild(requirementElements.size(), rows.size())) {
            rebuild(rows);
            return;
        }
        for (int index = 0; index < rows.size(); index++) {
            val row = rows.get(index);
            val element = requirementElements.get(index);
            element.update(row);
        }
    }

    /**
     * Whether the rows have to be rebuilt rather than updated in place.
     *
     * @param currentRows  how many rows the card currently holds
     * @param incomingRows how many rows the incoming payload carries
     * @return true when the counts differ. This is the only sound signal available: the server sorts
     *         requirements by id, so an equal count means the same requirements in the same order.
     */
    static boolean needsRebuild(int currentRows, int incomingRows) {
        return currentRows != incomingRows;
    }

    /**
     * Glyph shown on the collapse control. A collapsed card is already hidden, so it offers the
     * action that would bring the rows back.
     *
     * @return {@link #EXPAND_GLYPH} when collapsed, {@link #COLLAPSE_GLYPH} otherwise
     */
    static String stateGlyph(boolean collapsed) {
        return collapsed ? EXPAND_GLYPH : COLLAPSE_GLYPH;
    }

    /**
     * Tooltip on the collapse control, paired with {@link #stateGlyph(boolean)} by the same polarity.
     *
     * @return {@link #EXPAND_TOOLTIP} when collapsed, {@link #COLLAPSE_TOOLTIP} otherwise
     */
    static String stateTooltip(boolean collapsed) {
        return collapsed ? EXPAND_TOOLTIP : COLLAPSE_TOOLTIP;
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

    /**
     * Replaces the card title. A null name renders as a blank title rather than throwing - see
     * {@link #text(String)}.
     *
     * @param displayName the new title, as the server resolved it
     */
    public void setDisplayName(String displayName) {
        titleText.setValue(text(displayName));
    }

    /**
     * Shows or hides the whole card. Note the polarity: pinned means <em>enabled</em>. That is the
     * inverse of what {@code QuestHudState} stores, which keeps the ids of <em>hidden</em> quests.
     *
     * @param pinned true to show the card, false to disable it
     */
    public void setPinned(boolean pinned) {
        setEnabled(pinned);
    }

    /**
     * Folds or unfolds the requirement rows and re-labels the control to the action it now offers.
     *
     * @param collapsed true to hide the rows and show the expand control
     */
    public void setCollapsed(boolean collapsed) {
        stateText.setValue(stateGlyph(collapsed))
                .setTooltip(stateTooltip(collapsed));
        requirementLayout.setEnabled(!collapsed);
    }
}
