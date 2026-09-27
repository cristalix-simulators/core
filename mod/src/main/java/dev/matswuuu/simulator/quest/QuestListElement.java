package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.element.details.DetailsContentSelectedEvent;
import dev.matswuuu.simulator.element.details.DetailsElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.quest.payload.MenuSettings;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestBranch;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestData;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.easing.EasingFunc;
import gg.cristalix.enginex.animation.simple.SimpleAnimation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.MinecraftColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.HoverEvent;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Setter;

import java.util.List;
import java.util.function.Consumer;

/**
 * Quest branch list: one {@link DetailsElement} per branch, one row per quest.
 * Mirrors the stage list of {@code GuideMenu}.
 */
public class QuestListElement extends CarvedRectangle {

    public static final double PANEL_WIDTH = 400;

    private static final double PADDING = 14;
    private static final double SCROLL_BAR = 14;
    private static final double SPACING = 10;
    private static final double DETAILS_INSET = 10;
    private static final double SUMMARY_HEIGHT = 16;
    private static final double ARROW_SLOT = 16 + 8;
    private static final double SEPARATOR_HEIGHT = 2;
    private static final double SELECT_DURATION = 0.12;
    private static final double DEFAULT_SELECTED_SCALE = 1.1;

    private final VerticalScrollView<VerticalLayout> branchesScroll;
    private DetailsElement activeDetails;
    private Color selectedColor = Palette.BLUE;
    private double selectedScale = DEFAULT_SELECTED_SCALE;
    private Container selectedRow;
    private DetailsElement selectedDetails;
    @Setter
    private Consumer<QuestData> onQuestSelected;

    public QuestListElement() {
        setColor(AbstractMenu.BACKGROUND_COLOR);

        this.branchesScroll = new VerticalScrollView<>(VerticalLayout.class)
                .setPos(new V3(PADDING, PADDING));
        branchesScroll.getBar().setColor(Palette.GRAY_DARK_62);
        branchesScroll.getHandle().setColor(Palette.GRAY_62);
        branchesScroll.getLayout().setSpacing(SPACING);
        addChild(branchesScroll);
    }

    @Override
    public CarvedRectangle setSize(V3 size) {
        super.setSize(size);
        branchesScroll.setSize(new V3(
                Math.max(size.getX() - PADDING * 2 - SCROLL_BAR, 0),
                Math.max(size.getY() - PADDING * 2, 0)
        ));
        for (DetailsElement details : branchesScroll.getLayout().getChildren(DetailsElement.class)) {
            applyWidths(details);
        }
        return this;
    }

    public QuestListElement setStyle(MenuSettings.QuestList style) {
        if (style == null) {
            return this;
        }
        if (style.getSelectedColor() != null) {
            selectedColor = new Color(style.getSelectedColor());
        }
        if (style.getSelectedScale() > 0) {
            selectedScale = style.getSelectedScale();
        }
        return this;
    }

    public QuestListElement setBranches(List<QuestBranch> branches) {
        branchesScroll.clearChildren();
        activeDetails = null;
        selectedRow = null;
        selectedDetails = null;

        for (QuestBranch branch : branches) {
            DetailsElement details = createDetails();
            branchesScroll.addChild(details);
            details.setSummary(summary(branch, details));
            // Children go in directly so that only quest rows are clickable: DetailsElement#addContent
            // wires every child to selectContent, and that early-returns on an already selected
            // child, which would make the second click a no-op instead of an unselect.
            details.getContentLayout().addChild(separator(details));

            for (QuestData quest : branch.getQuests().values()) {
                details.getContentLayout().addChild(questRow(quest, details));
            }
        }
        return this;
    }

    private DetailsElement createDetails() {
        DetailsElement details = new DetailsElement();
        details.setInset(DETAILS_INSET);
        details.setColor(AbstractMenu.BACKGROUND_COLOR);
        details.setToggleOnClick(false);
        details.setOnSummaryClick(wasOpen -> {
            if (wasOpen && activeDetails == details) {
                details.setOpen(false);
            } else {
                if (!wasOpen) {
                    details.setOpen(true);
                }
                activateDetails(details);
            }
        });
        return details;
    }

    private Container summary(QuestBranch branch, DetailsElement details) {
        long completed = branch.getQuests().values().stream()
                .filter(QuestData::isCompleted)
                .count();
        int total = branch.getQuests().size();

        Text nameText = new Text(branch.getDisplayName())
                .setFont(Font.MINECRAFT_FIVE)
                .setOriginAndAlign(Relative.LEFT);
        Text questsText = new Text(String.format("%s/%s", completed, total))
                .setColor(MinecraftColor.MINECRAFT_7)
                .setOriginAndAlign(Relative.RIGHT);
        return new Container()
                .setSize(new V3(summaryWidth(details), SUMMARY_HEIGHT))
                .addChild(nameText, questsText);
    }

    /**
     * The scale animation lives on the wrapper because {@link Text} re-runs its line
     * wrapping on every scale change, which would make the row jitter mid-animation.
     */
    private Container questRow(QuestData quest, DetailsElement details) {
        Text label = new Text(emoji(quest.isCompleted()) + " " + quest.getDisplayName())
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
                    hover ? Palette.BLUE_LIGHT : Palette.WHITE,
                    Animation.DEFAULT_ANIMATION_SPEED,
                    hover ? Animation.DEFAULT_OUT_ANIMATION : Animation.DEFAULT_IN_ANIMATION
            );
        });
        row.registerEvent(DetailsContentSelectedEvent.class, event -> {
            if (event.isSelected()) {
                label.setColor(selectedColor);
                animateRowScale(row, selectedScale);
            } else {
                // A summary click on another branch deselects through DetailsElement, so the
                // list state has to follow the row rather than assume toggleQuest did it.
                if (selectedRow == row) {
                    selectedRow = null;
                    selectedDetails = null;
                }
                label.setColor(row.isHover() ? Palette.BLUE_LIGHT : Palette.WHITE);
                animateRowScale(row, 1);
            }
        });
        return row;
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
        Container row = selectedRow;
        DetailsElement details = selectedDetails;
        selectedRow = null;
        selectedDetails = null;
        details.selectContent(null);
    }

    private static void animateRowScale(Container row, double scale) {
        SimpleAnimation.playScale(
                row,
                new V3(scale, scale, 1),
                SELECT_DURATION,
                EasingFunc.EASE_OUT_CIRC
        );
    }

    private Rectangle separator(DetailsElement details) {
        return new Rectangle()
                .setSize(new V3(rowWidth(details), SEPARATOR_HEIGHT))
                .setColor(Palette.GRAY_62);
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
        return Math.max(width - PADDING * 2 - SCROLL_BAR, 0);
    }

    private double rowWidth(DetailsElement details) {
        return contentWidth() - details.getInset().getX() * 2;
    }

    private double summaryWidth(DetailsElement details) {
        return Math.max(rowWidth(details) - ARROW_SLOT, 0);
    }

    private static String emoji(boolean completed) {
        return completed ? "§a\uE3F2§r" : "§c\uE3FB§r";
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
