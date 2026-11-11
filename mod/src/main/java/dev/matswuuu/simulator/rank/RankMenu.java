package dev.matswuuu.simulator.rank;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.scroll.LazyVerticalScroll;
import dev.matswuuu.simulator.glossary.GlossaryPreviewElement;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.input.Input;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.math.V3;

public class RankMenu extends AbstractMenu {

    private static final double LEFT_WIDTH = 466;
    private static final double RIGHT_WIDTH = 766;
    private static final double HEIGHT = 522;

    private static final int PREVIEW_ROWS = 7;
    private static final double PREVIEW_SPACING = 8;
    private static final V3 PREVIEW_SIZE = new V3(LEFT_WIDTH - 28 - 14, 68);

    // Left
    private LazyVerticalScroll previewScroll;
    // Right
    private Text displayNameText;

    public RankMenu() {
        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(10)
                .addChild();
        getRootElement()
                .addChild(layout);
        setHeader("Ранги");
    }

    private AbstractElement<?> leftBlock() {
        Input searchInput = new Input()
                .setSize(new V3(LEFT_WIDTH, 38))
                .setPos(new V3(14, 14));

        this.previewScroll = new LazyVerticalScroll()
                .setElementSize(PREVIEW_SIZE)
                .setGrid(1, PREVIEW_ROWS)
                .setSpacing(PREVIEW_SPACING);
        previewScroll.setPos(new V3(14, searchInput.getPosY() + searchInput.getSizeY() + 10));

//        previewScroll.setHasMoreData(this::hasMoreData);
//        previewScroll.setTotalCount(() -> totalCount);
//        previewScroll.setLoadedCount(objects::size);
//        previewScroll.setLoadMore(this::load);

        return new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(LEFT_WIDTH, HEIGHT))
                .addChild(searchInput, previewScroll);
    }

    private AbstractElement<?> rightBlock() {

    }

}
