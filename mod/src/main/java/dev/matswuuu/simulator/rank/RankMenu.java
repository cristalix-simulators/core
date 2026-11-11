package dev.matswuuu.simulator.rank;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.scroll.LazyVerticalScroll;
import dev.matswuuu.simulator.glossary.GlossaryPreviewElement;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.input.Input;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.List;

public class RankMenu extends AbstractMenu {

    private static final double LEFT_WIDTH = 466;
    private static final double RIGHT_WIDTH = 766;
    private static final double HEIGHT = 522;
    private static final double PADDING = 14;
    private static final double HEADER_SPACING = 14;
    private static final double TITLE_SCALE = 1.16;

    private static final int PREVIEW_ROWS = 6;
    private static final double PREVIEW_SPACING = 8;
    private static final V3 PREVIEW_SIZE = new V3(LEFT_WIDTH - 28 - 14, 68);

    // Left
    private LazyVerticalScroll previewScroll;
    // Right
    private Text displayNameText;
    private Text metricText;
    private VerticalLayout stagesLayout;

    public RankMenu() {
        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(10)
                .addChild(leftBlock(), rightBlock());
        getRootElement()
                .addChild(layout);
        setHeader("Ранги");
    }

    private AbstractElement<?> leftBlock() {
        Input searchInput = new Input()
                .setSize(new V3(LEFT_WIDTH - PADDING * 2, 38))
                .setPos(new V3(PADDING, PADDING));

        this.previewScroll = new LazyVerticalScroll()
                .setElementSize(PREVIEW_SIZE)
                .setGrid(1, PREVIEW_ROWS)
                .setSpacing(PREVIEW_SPACING);
        previewScroll.setPos(new V3(PADDING, searchInput.getPosY() + searchInput.getSizeY() + 10));

//        previewScroll.setHasMoreData(this::hasMoreData);
//        previewScroll.setTotalCount(() -> totalCount);
//        previewScroll.setLoadedCount(objects::size);
//        previewScroll.setLoadMore(this::load);

        return new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(LEFT_WIDTH, HEIGHT))
                .addChild(searchInput, previewScroll);
    }

    /**
     * The block that describes the condition the player picked on the left: its name, the
     * metric the ranks of the condition raise, and the ranks themselves.
     */
    private AbstractElement<?> rightBlock() {
        this.displayNameText = new Text("")
                .setScale(TITLE_SCALE)
                .setAutoSkip((RIGHT_WIDTH - PADDING * 2) / TITLE_SCALE)
                .setPos(new V3(PADDING, PADDING));
        this.metricText = new Text("")
                .setAutoSkip(RIGHT_WIDTH - PADDING * 2)
                .setColor(AbstractMenu.TEXT_SECONDARY)
                .setPos(new V3(PADDING, PADDING + displayNameText.getScaledSizeY() + 2));
        this.stagesLayout = new VerticalLayout()
                .setSpacing(RankStageElement.ROW_SPACING)
                .setPos(new V3(PADDING, PADDING + displayNameText.getScaledSizeY() + metricText.getScaledSizeY() + HEADER_SPACING));

        return new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(RIGHT_WIDTH, HEIGHT))
                .addChild(displayNameText, metricText, stagesLayout);
    }

    /**
     * Shows the condition the right block describes.
     *
     * @param displayName name of the condition, as it is written in the title of the block
     * @param metric      metric the ranks of the condition raise, as it is written under the title
     */
    public void setCondition(String displayName, String metric) {
        displayNameText.setValue(displayName == null ? "" : displayName);
        metricText.setValue(metric == null ? "" : metric);
        layoutRightBlock();
    }

    /**
     * Fills the right block with the ranks of the condition.
     */
    public void setStages(List<RankStage> stages) {
        stagesLayout.clearChildren();
        if (stages == null || stages.isEmpty()) {
            return;
        }

        double width = RIGHT_WIDTH - PADDING * 2;
        List<AbstractElement<?>> elements = new ArrayList<>(stages.size());
        for (int i = 0; i < stages.size(); i++) {
            elements.add(new RankStageElement(stages.get(i), width, i == stages.size() - 1));
        }
        stagesLayout.addChild(elements);
    }

    /**
     * Puts the ranks under the title of the condition. The title is written by the server
     * and may take more than one line, so the ranks follow it wherever it ends.
     */
    private void layoutRightBlock() {
        displayNameText.setPos(new V3(PADDING, PADDING));
        double y = PADDING + displayNameText.getScaledSizeY() + 2;
        metricText.setPos(new V3(PADDING, y));
        stagesLayout.setPos(new V3(PADDING, y + metricText.getScaledSizeY() + HEADER_SPACING));
    }

}
