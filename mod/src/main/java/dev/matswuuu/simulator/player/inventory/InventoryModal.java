package dev.matswuuu.simulator.player.inventory;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.menu.AbstractCanvasMenu;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.menu.AbstractModal;
import dev.matswuuu.simulator.element.scroll.LazyVerticalScroll;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.screen.AbstractGuiScreen;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Modal that shows the player's inventory items in a lazily loaded grid.
 *
 * <p>Items are requested from the server in batches while scrolling. Which items are
 * loaded is described by an {@link InventoryLoadStrategy}; the server resolves it,
 * so the modal never decides what the player owns.
 *
 * <p>Usage: {@code menu.addModal(modal); modal.setLoadStrategy(InventoryLoadStrategy.ofTypes(Pet.TYPE)); modal.open();}
 */
public class InventoryModal extends AbstractModal {

    public static final int DEFAULT_COLUMNS = 7;
    public static final int DEFAULT_ROWS = 4;
    private static final double SPACING = 8;

    @Getter
    private final LazyVerticalScroll scroll;
    private final VerticalLayout layout;

    private final List<GameObject> items = new ArrayList<>();
    private int totalCount = -1;
    private int requestGeneration;
    private String title = SimulatorI18n.of(SimulatorI18n.INVENTORY_MODAL_TITLE);

    @Getter
    private InventoryLoadStrategy loadStrategy = InventoryLoadStrategy.all();
    private Function<GameObject, AbstractElement<?>> elementFactory = InventoryItemElement::new;
    private Consumer<GameObject> onItemClick = item -> {};

    public InventoryModal() {
        this(DEFAULT_COLUMNS, DEFAULT_ROWS);
    }

    public InventoryModal(int columns, int rows) {
        this.scroll = new LazyVerticalScroll()
                .setEmptyText(SimulatorI18n.of(SimulatorI18n.INVENTORY_MODAL_EMPTY))
                .setElementSize(InventoryItemElement.SIZE)
                .setGrid(columns, rows)
                .setSpacing(SPACING);
        scroll.setHasMoreData(this::hasMoreData);
        scroll.setTotalCount(() -> totalCount);
        scroll.setLoadedCount(items::size);
        scroll.setLoadMore(this::load);

        this.layout = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(scroll);
        root.addChild(layout);
        setHeader(title);
    }

    @Override
    protected void setHeader(String title) {
        this.title = title;
        super.setHeader(title);
        header.setSizeX(scroll.getSizeX() + layout.getInset().getX() * 2);
    }

    public InventoryModal setTitle(String title) {
        setHeader(title);
        return this;
    }

    public InventoryModal setEmptyText(String emptyText) {
        scroll.setEmptyText(emptyText);
        return this;
    }

    public InventoryModal setGrid(int columns, int rows) {
        scroll.setGrid(columns, rows);
        setHeader(title);
        return this;
    }

    public InventoryModal setElementSize(V3 elementSize) {
        scroll.setElementSize(elementSize);
        return setGrid(scroll.getColumns(), scroll.getRows());
    }

    /**
     * Applied on the next {@link #open()} or {@link #refresh()}.
     */
    public InventoryModal setLoadStrategy(InventoryLoadStrategy loadStrategy) {
        this.loadStrategy = loadStrategy == null ? InventoryLoadStrategy.all() : loadStrategy;
        return this;
    }

    /**
     * Element created for every loaded item. Defaults to {@link InventoryItemElement}.
     */
    public InventoryModal setElementFactory(Function<GameObject, AbstractElement<?>> elementFactory) {
        this.elementFactory = elementFactory;
        return this;
    }

    public InventoryModal setOnItemClick(Consumer<GameObject> onItemClick) {
        this.onItemClick = onItemClick == null ? item -> {} : onItemClick;
        return this;
    }

    public List<GameObject> getItems() {
        return Collections.unmodifiableList(items);
    }

    public void open(InventoryLoadStrategy loadStrategy) {
        setLoadStrategy(loadStrategy);
        open();
    }

    @Override
    public void open() {
        super.open();
        refresh();
    }

    public void refresh() {
        reset();
        scroll.manualLoading();
    }

    private boolean hasMoreData() {
        return totalCount == -1 || totalCount > items.size();
    }

    private void reset() {
        items.clear();
        totalCount = -1;
        requestGeneration++;
        scroll.reset();
    }

    @SuppressWarnings("unchecked")
    private void load(int offset) {
        scroll.prepareLoading();

        int generation = requestGeneration;
        MessageService.get().sendAndAwait(
                InventoryModalItemsPayload.REQUEST_CHANNEL,
                new InventoryModalItemsPayload(offset, loadStrategy),
                InventoryModalItemsPayload.RESPONSE_CHANNEL,
                InventoryModalItemsPayload.class
        ).whenComplete((response, throwable) -> {
            if (generation != requestGeneration) return;

            if (throwable != null) {
                scroll.finishLoading();
                updateState();
                raiseError();
                LoggerUtils.error("Unexpected error while loading inventory modal items", throwable);
                return;
            }

            if (offset > 0 && response.getTotalCount() != totalCount) {
                refresh();
                return;
            }

            this.totalCount = response.getTotalCount();
            List<GameObject> batch = response.getItems() == null
                    ? Collections.<GameObject>emptyList()
                    : (List<GameObject>) response.getItems();
            items.addAll(batch);

            List<AbstractElement<?>> elements = new ArrayList<>(batch.size());
            for (GameObject item : batch) {
                elements.add(createElement(item));
            }
            scroll.appendLoadedChildren(elements);
            updateState();
            loadUntilScrollable(!batch.isEmpty());
        });
    }

    private AbstractElement<?> createElement(GameObject item) {
        AbstractElement<?> element = elementFactory.apply(item);
        element.registerEvent(MouseLeftClickEvent.class, event -> onItemClick.accept(item));
        return element;
    }

    private void updateState() {
        boolean hasMoreData = hasMoreData();
        boolean empty = items.isEmpty() && totalCount != -1 && !hasMoreData;
        scroll.updateLazyState(hasMoreData, empty);
    }

    /**
     * The scroll view requests the next batch only from a scroll event, which never fires
     * while the content still fits the viewport (large grids). Keep requesting batches until
     * the content overflows the viewport or the server runs out of items.
     */
    private void loadUntilScrollable(boolean batchNotEmpty) {
        if (!batchNotEmpty || !hasMoreData() || scroll.isLoading()) return;
        if (scroll.getLayout().getSize().getY() > scroll.getSize().getY()) return;
        scroll.loadNextBatch();
    }

    private void raiseError() {
        AbstractGuiScreen screen = getScreen();
        if (screen instanceof AbstractCanvasMenu) {
            ((AbstractCanvasMenu<?>) screen).raiseError(SimulatorI18n.of(SimulatorI18n.COMMON_UNEXPECTED_ERROR));
        }
    }

}
