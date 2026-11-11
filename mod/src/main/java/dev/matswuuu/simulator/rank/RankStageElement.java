package dev.matswuuu.simulator.rank;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.util.NumberUtils;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

/**
 * One rank of the right block of the rank menu: the badge with the number of the rank on
 * the left, what the rank asks for in the middle and the bonus it grants on the right.
 *
 * <p>The rank the player is working on is framed and the badges of the ranks are joined by
 * a line, so the eye finds the rank it is on without reading any of it.
 */
public class RankStageElement extends Container {

    /** Side of the square the number of the rank is drawn in. */
    public static final double BADGE_SIZE = 32;
    /** Gap between the badge and the text of the rank. */
    public static final double BADGE_GAP = 12;
    /** Padding inside the frame around the rank the player is working on. */
    public static final double CONTENT_PADDING = 10;
    /** Gap between the lines of the rank. */
    private static final double LINE_SPACING = 4;
    /** Height of the bar that shows the progress towards the rank. */
    private static final double PROGRESS_HEIGHT = 8;
    /** Width of the line that joins the badges of the ranks. */
    private static final double CONNECTOR_WIDTH = 2;
    /** Gap between two ranks. */
    public static final double ROW_SPACING = 10;

    /** Title of a rank the player has already reached. */
    private static final String TITLE_OBTAINED = "Ранг получен";
    /** Title of the rank the player is working on. */
    private static final String TITLE_NEXT = "Следующий ранг";

    private final Text badgeText;
    private final Text titleText;
    private final Text descriptionText;
    private final Text bonusText;
    private final Text progressText;
    private final ProgressBar progressBar;
    private final CarvedRectangle frame;
    private final Rectangle connector;

    /**
     * @param stage  the rank to show
     * @param width  width of the row
     * @param last   whether this is the last rank, in which case no line joins it to a next one
     */
    public RankStageElement(RankStage stage, double width, boolean last) {
        boolean next = stage.getState() == RankStage.State.NEXT;
        double textX = BADGE_SIZE + BADGE_GAP + CONTENT_PADDING;
        double textWidth = width - textX - CONTENT_PADDING;

        this.badgeText = new Text(badge(stage.getRank()))
                .setColor(next ? AbstractMenu.TEXT_PRIMARY : AbstractMenu.TEXT_SECONDARY)
                .setOriginAndAlign(Relative.CENTER);
        CarvedRectangle badge = new CarvedRectangle()
                .setColor(next ? AbstractMenu.SURFACE_RAISED : AbstractMenu.SURFACE_DIM)
                .setOutlineColor(next ? AbstractMenu.OUTLINE_SUBTLE : AbstractMenu.OUTLINE_MUTED)
                .setSize(new V3(BADGE_SIZE, BADGE_SIZE))
                .addChild(badgeText);

        String title = title(stage.getState());
        String requirement = emptyIfNull(stage.getRequirement());
        this.titleText = new Text(title)
                .setAutoSkip(textWidth)
                .setColor(AbstractMenu.TEXT_PRIMARY);
        this.descriptionText = new Text(requirement)
                .setAutoSkip(textWidth)
                .setColor(AbstractMenu.TEXT_SECONDARY);
        this.bonusText = new Text(emptyIfNull(stage.getBonus()))
                .setColor(AbstractMenu.SUCCESS);
        this.progressText = new Text(emptyIfNull(stage.getProgressText()))
                .setColor(AbstractMenu.TEXT_SECONDARY);
        this.progressBar = new ProgressBar()
                .setCarveSize(2)
                .setSize(new V3(textWidth, PROGRESS_HEIGHT));
        progressBar.getBar().setColor(AbstractMenu.SUCCESS);

        // The lines of the rank are stacked under each other, the bonus sits on the line of
        // the first of them and the badge is level with it.
        double y = CONTENT_PADDING;
        double bottom = y;
        double firstLineY = y;

        if (!title.isEmpty()) {
            titleText.setPos(new V3(textX, y));
            bottom = y + titleText.getSizeY();
            y = bottom + LINE_SPACING;
        } else {
            titleText.setEnabled(false);
        }

        if (!requirement.isEmpty()) {
            descriptionText.setPos(new V3(textX, y));
            bottom = y + descriptionText.getSizeY();
            y = bottom + LINE_SPACING;
        } else {
            descriptionText.setEnabled(false);
        }

        if (stage.hasProgress()) {
            progressBar.setPos(new V3(textX, y));
            bottom = y + PROGRESS_HEIGHT;
            y = bottom + LINE_SPACING;
            progressText.setPos(new V3(textX, y));
            bottom = y + progressText.getSizeY();
            progressBar.setProgressInstant(stage.getProgress());
        } else {
            progressBar.setEnabled(false);
            progressText.setEnabled(false);
        }

        // The content is padded the same on both sides, and the row is never shorter than
        // the badge it carries.
        double contentHeight = Math.max(0, bottom - CONTENT_PADDING);
        double rowHeight = Math.max(BADGE_SIZE + CONTENT_PADDING * 2, CONTENT_PADDING * 2 + contentHeight);

        this.bonusText.setPos(new V3(-CONTENT_PADDING, firstLineY))
                .setOrigin(new V3(1, 0, 0))
                .setAlign(new V3(1, 0, 0));
        badge.setPos(new V3(0, CONTENT_PADDING));

        this.frame = new CarvedRectangle()
                .setColor(AbstractMenu.SURFACE_MUTED)
                .setOutlineColor(AbstractMenu.OUTLINE_SUBTLE)
                .setSize(new V3(width - BADGE_SIZE - BADGE_GAP, rowHeight))
                .setPos(new V3(BADGE_SIZE + BADGE_GAP, 0));
        frame.setEnabled(next);

        // The line reaches the badge of the next rank, which sits at the top of the next
        // row: the row itself is taller than the badge whenever the rank asks for more
        // than a single line.
        this.connector = new Rectangle()
                .setColor(AbstractMenu.SURFACE_DIVIDER)
                .setSize(new V3(CONNECTOR_WIDTH, rowHeight + ROW_SPACING - BADGE_SIZE))
                .setPos(new V3(BADGE_SIZE / 2 - CONNECTOR_WIDTH / 2, CONTENT_PADDING + BADGE_SIZE));
        connector.setEnabled(!last);

        setSize(new V3(width, rowHeight));
        addChild(frame, badge, connector, titleText, descriptionText, bonusText, progressBar, progressText);
    }

    /**
     * The number of the rank, written the way the badges of the mock show it: as a roman
     * numeral, and as the number itself when it is out of the range roman numerals cover.
     */
    private static String badge(int rank) {
        return NumberUtils.isRoman(rank) ? NumberUtils.toRoman(rank) : String.valueOf(rank);
    }

    /**
     * The title of the rank, which says where the player stands with it. A rank that is
     * still ahead has no title: all it has is the requirement it asks for.
     */
    private static String title(RankStage.State state) {
        switch (state) {
            case OBTAINED:
                return TITLE_OBTAINED;
            case NEXT:
                return TITLE_NEXT;
            default:
                return "";
        }
    }

    private static String emptyIfNull(String value) {
        return value == null ? "" : value;
    }
}
