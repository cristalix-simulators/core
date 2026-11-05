package dev.matswuuu.simulator.element.scroll;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.scrollview.type.LazyVerticalScrollView;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

@Accessors(chain = true)
@Setter
@Getter
public class LazyVerticalScroll extends LazyVerticalScrollView<GridLayout> {

    private final Text emptyText;

    private V3 elementSize = new V3();
    private IntSupplier totalCount = () -> -1;
    private IntSupplier loadedCount = () -> -1;
    private IntConsumer loadMore = offset -> {};

    public LazyVerticalScroll() {
        super(GridLayout.class);
        this.emptyText = new Text()
                .setScale(1.55)
                .setOriginAndAlign(Relative.CENTER);

        children = new ArrayList<>(children);
        children.add(emptyText);
        emptyText.setLastParent(this);
        markDirty();
    }

    @Override
    protected void setupHandleBar() {
        bar.setColor(AbstractMenu.SCROLL_BAR)
                .setSize(new V3(4, getSize().getY()))
                .setOriginAndAlign(Relative.TOP_RIGHT);
        handle.setColor(AbstractMenu.SCROLL_HANDLE)
                .setOriginAndAlign(Relative.TOP)
                .setSize(bar.getSize());
        needHandlePos = handle.getSize().getY() / 2;
    }

    @Override
    protected void onLoadingStateChanged(boolean isLoading) {
        super.onLoadingStateChanged(isLoading);

        boolean empty = getLayout().getChildren().isEmpty();
        emptyText.setEnabled(empty);
        bar.setEnabled(!empty);
    }

    @Override
    public void setHasMoreData(BooleanSupplier hasMoreData) {
        super.setHasMoreData(() -> {
            boolean has = hasMoreData.getAsBoolean();
            getLoadingElement().setEnabled(has);
            return has;
        });
    }

    private void resize() {
        double horizontalSpacing = getLayout().getHorizontalSpacing();
        double verticalSpacing = getLayout().getVerticalSpacing();
        int columns = getColumns();
        int rows = getRows();

        double withBar = !isDisableBarOnInactive() || getLayoutMaxOffset() != 0 ? 10 + getBar().getSizeX() : 0;
        setSize(new V3(
                elementSize.getX() * columns + horizontalSpacing * (columns - 1) + withBar,
                elementSize.getY() * rows + verticalSpacing * (rows - 1)
        ));
        emptyText.setAutoSkip(getSizeX() * 0.6);
    }

    public LazyVerticalScroll setEmptyText(String text) {
        emptyText.setValue(text);
        return this;
    }

    public LazyVerticalScroll setColumns(int columns) {
        getLayout().setColumns(columns);
        resize();
        return this;
    }

    public int getColumns() {
        return getLayout().getColumns();
    }

    public LazyVerticalScroll setRows(int rows) {
        getLayout().setRows(rows);
        resize();
        return this;
    }

    public int getRows() {
        return getLayout().getRows();
    }

    public LazyVerticalScroll setGrid(int columns, int rows) {
        setColumns(columns);
        setRows(rows);
        return this;
    }

    public LazyVerticalScroll setSpacing(double spacing) {
        getLayout().setSpacing(spacing);
        resize();
        return this;
    }

    public LazyVerticalScroll setLoadMore(IntConsumer loadMore) {
        this.loadMore = loadMore;
        setOnLoadMore(() -> loadMore.accept(loadedCount.getAsInt()));
        return this;
    }

    public void reset() {
        clearChildren();
        finishLoading();
        emptyText.setEnabled(false);
    }

    public void prepareLoading() {
        emptyText.setEnabled(false);
    }

    public void renderLoadedChildren(List<AbstractElement<?>> elements) {
        clearChildren();
        if (isLoading()) {
            onBatchReceived(elements);
        } else {
            addChild(elements);
        }
    }

    /**
     * Appends a batch without clearing the already rendered children, so the scroll
     * offset is kept between batches.
     */
    public void appendLoadedChildren(List<AbstractElement<?>> elements) {
        if (isLoading()) {
            onBatchReceived(elements);
        } else {
            addChild(elements);
        }
    }

    public void updateLazyState(boolean hasMoreData, boolean empty) {
        getLoadingElement().setEnabled(hasMoreData);
        emptyText.setEnabled(empty);
        bar.setEnabled(getChildCount() > 1); // 1 - loading element
    }

}
