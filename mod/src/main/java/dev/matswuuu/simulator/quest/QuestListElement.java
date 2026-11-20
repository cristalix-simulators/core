package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.element.details.DetailsContentSelectedEvent;
import dev.matswuuu.simulator.element.details.DetailsElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.menu.MenuBackgroundSettings;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestBranch;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestData;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.simple.SimpleAnimation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.HoverEvent;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.event.tick.PostRenderEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class QuestListElement extends CarvedRectangle {

    public static final double PANEL_WIDTH = 400;

    private static final double PADDING = 14;
    private static final double SCROLL_BAR = 14;
    private static final double SPACING = 10;
    private static final double DETAILS_INSET = 10;
    private static final double SUMMARY_HEIGHT = 16;
    private static final double ARROW_SLOT = 16 + 8;
    private static final double SEPARATOR_HEIGHT = 2;

    private final VerticalScrollView<VerticalLayout> branchesScroll;
    private DetailsElement activeDetails;
    private Color selectedColor = AbstractMenu.ACCENT;
    private Container selectedRow;
    private DetailsElement selectedDetails;
    @Setter
    private Consumer<QuestData> onQuestSelected;
    @Setter
    private Consumer<QuestData> onQuestDeselected;
    @Setter
    private Consumer<QuestBranch> onBranchOpened;

    private boolean barVisible = true;

    public QuestListElement() {
        setColor(AbstractMenu.BACKGROUND_COLOR);

        this.branchesScroll = new VerticalScrollView<>(VerticalLayout.class)
                .setPos(new V3(PADDING, PADDING))
                .setDisableBarOnInactive(true);
        branchesScroll.getBar().setColor(AbstractMenu.SCROLL_BAR);
        branchesScroll.getHandle().setColor(AbstractMenu.SCROLL_HANDLE);
        branchesScroll.getLayout().setSpacing(SPACING);
        branchesScroll.registerEvent(PostRenderEvent.class, event -> syncScrollBarSlot());
        addChild(branchesScroll);
    }

    @Override
    public CarvedRectangle setSize(V3 size) {
        super.setSize(size);
        applyScrollSize();
        return this;
    }

    private void applyScrollSize() {
        branchesScroll.setSize(new V3(
                Math.max(getSizeX() - PADDING * 2 - scrollBarSlot(), 0),
                Math.max(getSizeY() - PADDING * 2, 0)
        ));
        for (DetailsElement details : branchesScroll.getLayout().getChildren(DetailsElement.class)) {
            applyWidths(details);
        }
    }

    /**
     * The bar draws over the content, so its slot is only reserved while it is visible.
     * The scroll decides that in its own render pass, hence the re-layout on the change.
     */
    private void syncScrollBarSlot() {
        boolean visible = branchesScroll.getBar().isEnabled();
        if (visible == barVisible) {
            return;
        }
        barVisible = visible;
        applyScrollSize();
    }

    private double scrollBarSlot() {
        return branchesScroll.getBar().isEnabled() ? SCROLL_BAR : 0;
    }

    /**
     * The selected scale of the list style is not a row concern: it is applied to the
     * matching graph node, which {@link QuestMenu} reads from the same settings.
     */
    public QuestListElement setStyle(MenuBackgroundSettings.QuestList style) {
        if (style == null) {
            return this;
        }
        if (style.getSelectedColor() != null) {
            selectedColor = new Color(style.getSelectedColor());
        }
        return this;
    }

    public QuestListElement setBranches(List<QuestBranch> branches, String branchId) {
        branchesScroll.clearChildren();
        activeDetails = null;
        selectedRow = null;
        selectedDetails = null;

        List<DetailsElement> created = new ArrayList<>(branches.size());
        for (QuestBranch branch : branches) {
            DetailsElement details = createDetails(branch);
            branchesScroll.addChild(details);
            created.add(details);
            details.setSummary(summary(branch, details));
            // Children go in directly so that only quest rows are clickable: DetailsElement#addContent
            // wires every child to selectContent, and that early-returns on an already selected
            // child, which would make the second click a no-op instead of an unselect.

            Rectangle separator = new Rectangle()
                    .setSize(new V3(rowWidth(details), SEPARATOR_HEIGHT))
                    .setColor(AbstractMenu.TEXT_SECONDARY);
            details.getContentLayout().addChild(separator);

            for (QuestData quest : branch.getQuests().values()) {
                details.getContentLayout().addChild(questRow(quest, details));
            }
        }

        // Every branch is built collapsed, so without this the menu comes up on an empty
        // graph until the player clicks a summary. setOpen alone stays quiet: the summary
        // consumer is only wired to the click, so opening the branch here has to go
        // through openBranch to reach onBranchOpened.
        int initial = initialBranchIndex(branches, branchId);
        if (initial >= 0) {
            DetailsElement details = created.get(initial);
            details.setOpen(true);
            openBranch(branches.get(initial), details);
        }
        return this;
    }

    /**
     * The payload carries the id of the branch the menu should open; an absent, unknown, or
     * unavailable id falls back to the first available branch, so the menu never comes up on a
     * locked graph. The id is compared against, not the display name, which is localized text. An
     * unavailable id falls back rather than opening, because a branch the player has not unlocked
     * is not a branch to show them.
     *
     * <p>Returns -1 when there is nothing to open, which is the empty list and the case where
     * every branch is locked alike. The second leaves the list up with no branch open and the
     * graph empty; the first leaves it blank.
     */
    static int initialBranchIndex(List<QuestBranch> branches, String branchId) {
        if (branchId != null) {
            for (int i = 0; i < branches.size(); i++) {
                QuestBranch branch = branches.get(i);
                if (branch.isAvailable() && branchId.equals(branch.getId())) {
                    return i;
                }
            }
        }
        for (int i = 0; i < branches.size(); i++) {
            if (branches.get(i).isAvailable()) {
                return i;
            }
        }
        return -1;
    }

    private DetailsElement createDetails(QuestBranch branch) {
        DetailsElement details = new DetailsElement();
        details.setInset(DETAILS_INSET);
        details.setColor(AbstractMenu.BACKGROUND_COLOR);
        details.setToggleOnClick(false);
        details.setOnSummaryClick(wasOpen -> {
            // A locked branch is listed so the player can see it exists, but it does not open.
            // Gating the summary click is the whole gate: the content stays collapsed, so its
            // rows are never on screen to be hit.
            if (!branch.isAvailable()) {
                return;
            }
            if (wasOpen && activeDetails == details) {
                details.setOpen(false);
            } else {
                if (!wasOpen) {
                    details.setOpen(true);
                }
                openBranch(branch, details);
            }
        });
        return details;
    }

    /**
     * Runs when a branch becomes the open one. The graph is built from the payload
     * here rather than up front, so the menu only ever holds the visible branch nodes.
     */
    private void openBranch(QuestBranch branch, DetailsElement details) {
        if (activeDetails != null && activeDetails != details) {
            activeDetails.setOpen(false);
        }
        activateDetails(details);
        if (onBranchOpened != null) {
            onBranchOpened.accept(branch);
        }
    }

    private Container summary(QuestBranch branch, DetailsElement details) {
        // Gated on acceptance for the reason marker is: isCompleted reads live player state, so a
        // quest the player has never taken can read as finished. Counting it here would put a
        // number over the branch that a row of the same branch renders as an untaken circle.
        long completed = branch.getQuests().values().stream()
                .filter(quest -> quest.isAccepted() && quest.isCompleted())
                .count();
        int total = branch.getQuests().size();

        Text nameText = new Text(branch.getDisplayName())
                .setFont(Font.MINECRAFT_FIVE)
                .setOriginAndAlign(Relative.LEFT);
        // Only a locked branch is dimmed. An available one keeps the color the text comes with,
        // so a default this class never chose is not pinned here.
        if (!branch.isAvailable()) {
            nameText.setColor(AbstractMenu.TEXT_SECONDARY);
        }
        Text questsText = new Text(String.format("%s/%s", completed, total))
                .setColor(AbstractMenu.TEXT_HINT)
                .setOriginAndAlign(Relative.RIGHT);
        return new Container()
                .setSize(new V3(summaryWidth(details), SUMMARY_HEIGHT))
                .addChild(nameText, questsText);
    }

    /**
     * The row is a container so the click target and the selection identity are the row
     * itself; the label only carries the text and its selection color.
     */
    private Container questRow(QuestData quest, DetailsElement details) {
        Text label = new Text(marker(quest) + " " + TextUtil.getLocalizedText(quest.getDisplayName()))
                .setClientAutoSkip(rowWidth(details) / 2);

        Container row = new Container()
                .setSize(label.getSize())
                .addChild(label);
        row.registerEvent(MouseLeftClickEvent.class, event -> toggleQuest(row, details, quest));
        row.registerEvent(HoverEvent.class, event -> {
            if (row == selectedRow) {
                return;
            }
            boolean hover = event.isHover();
            SimpleAnimation.playColor(
                    label,
                    hover ? AbstractMenu.ACCENT_HOVER : AbstractMenu.TEXT_PRIMARY,
                    Animation.DEFAULT_ANIMATION_SPEED,
                    hover ? Animation.DEFAULT_OUT_ANIMATION : Animation.DEFAULT_IN_ANIMATION
            );
        });
        row.registerEvent(DetailsContentSelectedEvent.class, event -> {
            if (event.isSelected()) {
                label.setColor(selectedColor);
            } else {
                // A summary click on another branch deselects through DetailsElement, so the
                // list state has to follow the row rather than assume toggleQuest did it.
                if (selectedRow == row) {
                    selectedRow = null;
                    selectedDetails = null;
                    if (onQuestDeselected != null) {
                        onQuestDeselected.accept(quest);
                    }
                }
                label.setColor(row.isHover() ? AbstractMenu.ACCENT_HOVER : AbstractMenu.TEXT_PRIMARY);
            }
        });
        return row;
    }

    /**
     * The mark in front of a quest's name: a green tick once it is finished, that same tick in yellow
     * once the player is working on it, an empty circle while it is still to be taken. Without the
     * middle case an accepted quest is indistinguishable from an available one, and the list would
     * offer a claim the server refuses.
     *
     * <p>Acceptance gates, and completion only refines; the order is the one
     * {@code QuestMenu#stateOf} resolves its nodes in. The two render the same fact in two
     * places — the row here and the node on the graph — so they have to agree: isCompleted
     * reads live player state for the requirement types that measure against it, and testing
     * it first would tick off a quest the player has never taken and that its own node still
     * offers as available to take.
     */
    private static String marker(QuestData quest) {
        if (!quest.isAccepted()) {
            return "§c\uE3FB§r";
        }
        return quest.isCompleted() ? "§a\uE3F2§r" : "§e\uE3F2§r";
    }

    private void toggleQuest(Container row, DetailsElement details, QuestData quest) {
        if (row == selectedRow) {
            clearSelection();
            return;
        }

        clearSelection();
        selectedRow = row;
        selectedDetails = details;
        details.selectContent(row);
        if (onQuestSelected != null) {
            onQuestSelected.accept(quest);
        }
    }

    private void clearSelection() {
        if (selectedRow == null) {
            return;
        }
        DetailsElement details = selectedDetails;
        selectedRow = null;
        selectedDetails = null;
        details.selectContent(null);
    }

    /**
     * Only the summary container and the separator are fixed width, so they are
     * the only parts that need a resize pass.
     */
    private void applyWidths(DetailsElement details) {
        Container summary = (Container) details.getSummary();
        if (summary != null) {
            summary.setSize(new V3(summaryWidth(details), SUMMARY_HEIGHT));
        }
        if (details.getContentLayout().getChildCount() > 0) {
            Rectangle line = (Rectangle) details.getContentLayout().getChild(0);
            line.setSize(new V3(rowWidth(details), SEPARATOR_HEIGHT));
        }
    }

    /**
     * Payload arrives before the screen is sized, so the panel width falls back to
     * {@link #PANEL_WIDTH} until {@link #setSize(V3)} corrects it.
     */
    private double contentWidth() {
        double width = getSizeX() > 0 ? getSizeX() : PANEL_WIDTH;
        return Math.max(width - PADDING * 2 - scrollBarSlot(), 0);
    }

    private double rowWidth(DetailsElement details) {
        return contentWidth() - details.getInset().getX() * 2;
    }

    private double summaryWidth(DetailsElement details) {
        return Math.max(rowWidth(details) - ARROW_SLOT, 0);
    }

    private void activateDetails(DetailsElement details) {
        if (activeDetails == details) {
            return;
        }
        if (activeDetails != null) {
            activeDetails.setOutlineForced(false);
            activeDetails.selectContent(null);
        }
        activeDetails = details;
        details.setOutlineForced(null);
    }

}
