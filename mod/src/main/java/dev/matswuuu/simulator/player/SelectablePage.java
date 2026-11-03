package dev.matswuuu.simulator.player;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.SortingModal;
import dev.matswuuu.simulator.element.confirmation.ConfirmEvent;
import dev.matswuuu.simulator.element.confirmation.ConfirmationElement;
import dev.matswuuu.simulator.element.confirmation.ConfirmationModal;
import dev.matswuuu.simulator.element.donate.DonateModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.inventory.DeleteItemsUpdatePayload;
import dev.matswuuu.simulator.player.inventory.InventorySortSettings;
import dev.matswuuu.simulator.player.inventory.RequestLoadItemsPayload;
import dev.matswuuu.simulator.player.inventory.SelectableItemUpdatePayload;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.AbstractButton;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.scrollview.type.LazyVerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Setter;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public abstract class SelectablePage<T extends GameObject> extends InventoryPage {

    protected final Text limitText;

    protected final Container sortSettingsContainer;
    protected final LazyVerticalScrollView<GridLayout> scroll;
    protected final Text emptyTextElement;
    protected final AbstractButton<?> deleteButton;
    protected final SortingModal sortingModal;
    protected final AbstractButton<?> sortButton;

    protected SortingModal.SortConfig sortConfig = new SortingModal.SortConfig(
            SortingModal.RarityMode.DESC,
            SortingModal.StatDirection.DESC,
            Collections.emptyList()
    );

    private final List<T> items = new ArrayList<>();
    private final String pageId;
    @Setter
    private boolean selectionEnabled = true;
    private boolean deletionEnabled = true;
    @Setter
    private boolean lockEnabled = true;
    @Setter
    private Function<T, Boolean> deletableFilter = item -> true;

    private int maxSelected = -1;
    private int totalCount = -1;

    public SelectablePage(InventoryMenu menu, String pageId, String displayName) {
        super(menu);
        this.pageId = pageId;

        this.iconElement = new PageIconElement(displayName, this);

        this.limitText = new Text()
                .setPos(new V3(-14, 0))
                .setOriginAndAlign(Relative.RIGHT)
                .setTooltip(SimulatorI18n.of(SimulatorI18n.INVENTORY_LIMIT_TOOLTIP));

        this.sortSettingsContainer = new Container();
        this.scroll = new LazyVerticalScrollView<>(GridLayout.class);
        scroll.getHandle()
                .setColor(AbstractMenu.SCROLL_HANDLE);
        scroll.getBar()
                .setColor(AbstractMenu.SCROLL_BAR);
        scroll.getLayout()
                .setColumns(9)
                .setSpacing(8);
        scroll.setHasMoreData(() -> {
            boolean has = hasMoreData();
            scroll.getLoadingElement().setEnabled(has);
            return has;
        });
        scroll.setOnLoadMore(() -> load(items.size()));

        this.emptyTextElement = new Text()
                .setScale(1.55)
                .setClientAutoSkip((getSizeX() - 28 * 2) / 2)
                .setOriginAndAlign(Relative.CENTER);

        this.deleteButton = deleteButton();

        this.sortingModal = new SortingModal();
        sortingModal.setOnApply(this::applySortConfig);
        menu.addModal(sortingModal);

        this.sortButton = sortButton();
        sortSettingsContainer.addChild(sortButton);

        setSortSettingsEnabled(false);
        setLoadingEnabled(false);
        addChild(sortSettingsContainer, scroll, emptyTextElement, deleteButton);
    }

    protected abstract SelectableItemElement<T> createElement(T item);

    @Override
    public Container setSize(V3 size) {
        super.setSize(size);
        sortSettingsContainer.setSize(new V3(size.getX(), 38));
        setSortSettingsEnabled(sortSettingsContainer.isEnabled());
        return this;
    }

    private Button deleteButton() {
        ConfirmationElement confirmationElement = new ConfirmationElement();
        confirmationElement.setMessage(SimulatorI18n.of(SimulatorI18n.INVENTORY_DELETE_CONFIRM));
        confirmationElement.registerEvent(ConfirmEvent.class, event -> {
            if (!event.isConfirmed()) return;

            @SuppressWarnings("rawtypes")
            Set<SelectableItemElement> toRemove = scroll.getChildren(SelectableItemElement.class).stream()
                    .filter(SelectableItemElement::isMarkedForDeletion)
                    .collect(Collectors.toSet());
            scroll.removeChild(toRemove.toArray(new AbstractElement<?>[0]));

            Set<UUID> itemIds = toRemove.stream()
                    .map(element -> ((IdentifiableGameObject) element.getItem()).getId())
                    .collect(Collectors.toSet());
            DeleteItemsUpdatePayload payload = new DeleteItemsUpdatePayload(pageId, itemIds);
            MessageService.get().sendJson("sim:inv-delete", payload);
            updateDeleteButton();
        });
        ConfirmationModal confirmationModal = new ConfirmationModal(confirmationElement);
        menu.addModal(confirmationModal);

        Button deleteButton = new Button("\uE3F8")
                .setButtonColor(AbstractMenu.DANGER_BUTTON)
                .setSize(new V3(64, 64))
                .setPos(new V3(14 + 14, 14))
                .setOrigin(Relative.BOTTOM_LEFT)
                .setAlign(Relative.BOTTOM_RIGHT);
        deleteButton.getTextElement()
                .setScale(2)
                .setPos(new V3(2, 0));
        deleteButton.registerEvent(ButtonLeftActionEvent.class, event -> confirmationModal.open());

        return deleteButton;
    }

    private Button sortButton() {
        Button sortButton = new Button(SimulatorI18n.of(SimulatorI18n.SORTING_TITLE))
                .setOriginAndAlign(Relative.RIGHT);
        sortButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            DonateModal.requestState("game-object-sorter")
                    .thenAccept(response -> {
                        if (response.isBought()) {
                            sortingModal.setPageContext(menu.getPlayerId(), pageId);
                            sortingModal.open();
                        } else {
                            DonateModal donateModal = menu.getDonateModal();
                            donateModal.load("game-object-sorter");
                            donateModal.setOnSuccessPurchase(() -> {
                                sortingModal.setPageContext(menu.getPlayerId(), pageId);
                                sortingModal.open();
                            });
                            donateModal.open();
                        }
                    })
                    .exceptionally(e -> {
                        LoggerUtils.error("Failed to open sorting modal", e);
                        return null;
                    });
        });
        return sortButton;
    }

    private boolean isPlayerInteractionEnabled() {
        UUID selfId = Enginex.getPlayer().getUniqueID();
        return selfId.equals(menu.getPlayerId());
    }

    public boolean isSelectionEnabled() {
        return isPlayerInteractionEnabled() && selectionEnabled;
    }

    public boolean isDeletionEnabled() {
        return isPlayerInteractionEnabled() && deletionEnabled;
    }

    public boolean isDeletable(T item) {
        return deletableFilter.apply(item);
    }

    public void setDeletionEnabled(boolean deletionEnabled) {
        this.deletionEnabled = deletionEnabled;
        deleteButton.setEnabled(deletionEnabled);
    }

    public void setSortSettingsEnabled(boolean sortEnabled) {
        sortSettingsContainer.setEnabled(sortEnabled);
        if (sortEnabled) {
            scroll.setPos(new V3(0, sortSettingsContainer.getScaledSizeY() + 10));
            scroll.setSize(getSize().subtract(new V3(14, 38 + 10)));
        } else {
            scroll.setPos(new V3());
            scroll.setSize(getSize().subtract(new V3(14, 0)));
        }
    }

    public boolean isLockEnabled() {
        return isPlayerInteractionEnabled() && lockEnabled;
    }

    private boolean hasMoreData() {
        return totalCount == -1 || totalCount > items.size();
    }

    /**
     * The lazy scroll view only requests the next batch from a scroll event, and
     * {@code tryLoadMore()} bails out while the content is not scrollable yet. A batch
     * that still fits the viewport therefore leaves every remaining item unreachable, so
     * keep requesting batches until the content overflows the viewport or the server runs
     * out of items.
     *
     * @param batchNotEmpty whether the last response actually delivered items
     */
    private void loadUntilScrollable(boolean batchNotEmpty) {
        if (!batchNotEmpty || !hasMoreData() || scroll.isLoading()) return;
        if (scroll.getLayout().getSize().getY() > scroll.getSize().getY()) return;
        scroll.loadNextBatch();
    }

    @SuppressWarnings("unchecked")
    private void load(int offset) {
        emptyTextElement.setEnabled(false);

        MessageService.get().sendAndAwait(
                "sim:inv-items-req",
                new RequestLoadItemsPayload(menu.getPlayerId(), pageId, offset, toSortSettings(sortConfig)),
                "sim:inv-items-res",
                RequestLoadItemsPayload.class
        ).thenAccept(response -> {
            if (offset > 0 && response.getCount() != totalCount) {
                reset();
                // Re-arm through the scroll view: reset() drops the loading state, and
                // onBatchReceived() discards everything while it is not loading.
                scroll.manualLoading();
                return;
            }

            this.maxSelected = response.getMaxSelected();
            this.totalCount = response.getCount();
            List<T> batch = (List<T>) response.getItems();
            items.addAll(batch);
            renderBatch(batch);

            if (response.getLimit() > 0) {
                limitText.setValue(SimulatorI18n.of(SimulatorI18n.INVENTORY_LIMIT_VALUE, totalCount, response.getLimit()));
            } else {
                limitText.setValue("");
            }

            loadUntilScrollable(!batch.isEmpty());
        }).exceptionally(ex -> {
            scroll.clearChildren();
            renderBatch(items);
            menu.raiseError(SimulatorI18n.of(SimulatorI18n.COMMON_UNEXPECTED_ERROR));
            LoggerUtils.error("Unexpected error while loading items", ex);
            return null;
        });
    }

    private void reset() {
        items.clear();
        maxSelected = -1;
        totalCount = -1;
        scroll.clearChildren();
        scroll.finishLoading();
        scroll.setEnabled(true);
        emptyTextElement.setEnabled(false);
    }

    void sendUpdate(SelectableItemElement<T> element) {
        T item = element.getItem();

        SelectableItemUpdatePayload payload;
        if (item instanceof IdentifiableGameObject) {
            IdentifiableGameObject identifiable = (IdentifiableGameObject) item;
            payload = new SelectableItemUpdatePayload(
                    pageId,
                    identifiable.getId(),
                    item.getName(),
                    element.isSelected(),
                    element.isLocked()
            );
        } else {
            payload = new SelectableItemUpdatePayload(
                    pageId,
                    item.getName(),
                    element.isSelected(),
                    element.isLocked()
            );
        }
        MessageService.get().sendJson("sim:inv-upd-item", payload);
    }

    void setSelected(SelectableItemElement<T> element, boolean selected) {
        if (selected) {
            long selectedElementsCount = scroll.getChildren(SelectableItemElement.class).stream()
                    .filter(SelectableItemElement::isSelected)
                    .count();
            if (selectedElementsCount >= maxSelected) {
                menu.raiseError(SimulatorI18n.of(SimulatorI18n.INVENTORY_MAX_SELECTED_ERROR, maxSelected));
                return;
            }
        }
        element.setSelected(selected);
        sendUpdate(element);
    }

    void updateDeleteButton() {
        boolean deleteButtonEnabled = scroll.getChildren(SelectableItemElement.class).stream()
                .anyMatch(SelectableItemElement::isMarkedForDeletion);
        deleteButton.setEnabled(deleteButtonEnabled);

        menu.getRightPageIconLayout().setAlpha(deleteButtonEnabled ? 0 : 1);
        for (PageIconElement icon : menu.getRightPageIconLayout().getChildren(PageIconElement.class)) {
            icon.setActiveInstant(!deleteButtonEnabled);
            icon.setTooltip(deleteButtonEnabled ? null : icon.getDisplayName());
        }
    }

    /**
     * Appends the elements of a freshly received batch. The already rendered elements are
     * kept: {@code onBatchReceived()} snapshots the scroll offset before applying the batch
     * and restores the same pixel offset afterward, so clearing the layout here would make
     * that snapshot read an empty layout and snap the view back to the top on every batch.
     */
    private void renderBatch(List<T> batch) {
        List<SelectableItemElement<T>> elements = batch.stream()
                .filter(item -> {
                    if (!(item instanceof CountableItem)) return true;
                    BigNumber quantity = ((CountableItem) item).getQuantity();
                    return quantity == null || quantity.greaterThanOrEqual(1);
                })
                .map(this::createElement)
                .collect(Collectors.toList());
        scroll.onBatchReceived(elements);
        scroll.getLoadingElement().setEnabled(hasMoreData());

        boolean empty = scroll.getChildren(SelectableItemElement.class).isEmpty();
        emptyTextElement.setEnabled(empty);
        scroll.setEnabled(!empty);
    }

    @Override
    public void open() {
        super.open();
        refresh();
        menu.getHeader().getBackgroundCarved().addChild(limitText);
    }

    @Override
    public void close() {
        super.close();
        menu.getHeader().getBackgroundCarved().removeChild(limitText);
    }

    public void refresh() {
        sortingModal.setPageContext(menu.getPlayerId(), pageId);
        reset();
        scroll.manualLoading();
        updateDeleteButton();
    }

    /**
      * Applies a sorting configuration from {@link SortingModal} by reloading
      * items from the server with the new sort settings.
      */
    protected void applySortConfig(SortingModal.SortConfig config) {
        this.sortConfig = config;
        sortingModal.setSortConfig(config);
        reset();
        scroll.manualLoading();
        updateDeleteButton();
    }

    private static InventorySortSettings toSortSettings(SortingModal.SortConfig config) {
        if (config == null) {
            return new InventorySortSettings(
                    InventorySortSettings.RarityMode.DESC,
                    InventorySortSettings.StatDirection.DESC,
                    Collections.emptyList()
            );
        }
        InventorySortSettings.RarityMode rarityMode = config.getRarityMode() == SortingModal.RarityMode.ASC
                ? InventorySortSettings.RarityMode.ASC
                : InventorySortSettings.RarityMode.DESC;
        InventorySortSettings.StatDirection statDirection = config.getStatDirection() == SortingModal.StatDirection.ASC
                ? InventorySortSettings.StatDirection.ASC
                : InventorySortSettings.StatDirection.DESC;
        return new InventorySortSettings(rarityMode, statDirection, config.getOrderedStatNames());
    }

}
