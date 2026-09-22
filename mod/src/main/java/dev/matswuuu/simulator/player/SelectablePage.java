
package dev.matswuuu.simulator.player;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.SortingModal;
import dev.matswuuu.simulator.element.confirmation.ConfirmEvent;
import dev.matswuuu.simulator.element.confirmation.ConfirmationElement;
import dev.matswuuu.simulator.element.confirmation.ConfirmationModal;
import dev.matswuuu.simulator.element.donate.DonateModal;
import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.player.inventory.DeleteItemsUpdatePayload;
import dev.matswuuu.simulator.player.inventory.RequestLoadItemsPayload;
import dev.matswuuu.simulator.player.inventory.SelectableItemUpdatePayload;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.HasStats;
import dev.matswuuu.simulator.stat.Stat;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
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
import java.util.stream.Collectors;

public abstract class SelectablePage<T extends GameObject> extends InventoryPage {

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

    private int maxSelected = -1;
    private int totalCount = -1;

    public SelectablePage(InventoryMenu menu, String pageId, String displayName) {
        super(menu);
        this.pageId = pageId;

        this.iconElement = new PageIconElement(displayName, this);

        this.sortSettingsContainer = new Container()
                .setSize(new V3(getSizeX(), 38));
        this.scroll = new LazyVerticalScrollView<>(GridLayout.class);
        scroll.getHandle()
                .setColor(Palette.GREY_62);
        scroll.getBar()
                .setColor(Palette.GREY_DARK_62);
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
                .setScale(1.36)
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

    protected abstract List<T> sort(Collection<T> items);

    private Button deleteButton() {
        ConfirmationElement confirmationElement = new ConfirmationElement();
        confirmationElement.setMessage("Вы уверены, что действительно хотите удалить?");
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
                .setButtonColor(ButtonColor.RED)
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
        Button sortButton = new Button("Сортировка")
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

    @SuppressWarnings("unchecked")
    private void load(int offset) {
        emptyTextElement.setEnabled(false);

        MessageService.get().sendAndAwait(
                "sim:inv-items-req",
                new RequestLoadItemsPayload(menu.getPlayerId(), pageId, offset),
                "sim:inv-items-res",
                RequestLoadItemsPayload.class
        ).thenAccept(response -> {
            if (offset > 0 && response.getCount() != totalCount) {
                reset();
                load(0);
                return;
            }

            this.maxSelected = response.getMaxSelected();
            this.totalCount = response.getCount();
            items.addAll((Collection<? extends T>) response.getItems());
            renderItems();
        }).exceptionally(ex -> {
            renderItems();
            menu.raiseError("§cПроизошла непредвиденная ошибка");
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
                menu.raiseError(String.format("Выбрано максимальное количество: §a%s§r!", maxSelected));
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
        menu.getPageIconLayout().setAlpha(deleteButtonEnabled ? 0 : 1);
    }

    private void renderItems() {
        List<T> sorted = new ArrayList<T>(sort(items));
        Comparator<T> modalComparator = buildSortComparator();
        if (modalComparator != null) {
            sorted.sort(modalComparator);
        }
        List<SelectableItemElement<T>> elements = sorted.stream()
                .filter(item -> !(item instanceof CountableItem)
                        || ((CountableItem) item).getQuantity().greaterThanOrEqual(1))
                .map(this::createElement)
                .collect(Collectors.toList());
        scroll.clearChildren().onBatchReceived(elements);
        scroll.getLoadingElement().setEnabled(hasMoreData());

        boolean empty = elements.isEmpty();
        emptyTextElement.setEnabled(empty);
        scroll.setEnabled(!empty);
    }

    @Override
    public void open() {
        super.open();
        refresh();
    }

    public void refresh() {
        sortingModal.setPageContext(menu.getPlayerId(), pageId);
        reset();
        scroll.manualLoading();
        updateDeleteButton();
    }

    /**
     * Applies a sorting configuration from {@link SortingModal} and re-renders
     * already loaded items locally (view-only, no server state changes).
     */
    protected void applySortConfig(SortingModal.SortConfig config) {
        this.sortConfig = config;
        sortingModal.setSortConfig(config);
        renderItems();
    }

    /**
     * Builds the modal comparator: rarity as the primary key, then one key per
     * selected stat in priority order (lower ordinal means higher priority).
     * Returns {@code null} when the config disables all sorting so the subclass
     * {@link #sort(Collection)} order is preserved as-is.
     */
    protected Comparator<T> buildSortComparator() {
        Comparator<T> comparator = null;
        if (sortConfig.getRarityMode() == SortingModal.RarityMode.ASC) {
            comparator = Comparator.comparingInt(SelectablePage::getRarityOrdinal);
        } else if (sortConfig.getRarityMode() == SortingModal.RarityMode.DESC) {
            comparator = Comparator.<T>comparingInt(SelectablePage::getRarityOrdinal).reversed();
        }
        List<String> orderedStats = sortConfig.getOrderedStatNames();
        for (final String statName : orderedStats) {
            if (statName == null) {
                continue;
            }
            Comparator<Double> valueOrder = sortConfig.getStatDirection() == SortingModal.StatDirection.ASC
                    ? Comparator.naturalOrder() : Comparator.reverseOrder();
            Comparator<T> statComparator = Comparator.comparing(
                    (T item) -> getStatValue(item, statName),
                    Comparator.nullsLast(valueOrder)
            );
            comparator = comparator == null ? statComparator : comparator.thenComparing(statComparator);
        }
        return comparator;
    }

    private static int getRarityOrdinal(GameObject item) {
        if (!(item instanceof HasRarity)) {
            return 0;
        }
        Rarity rarity = ((HasRarity) item).getRarity();
        return rarity == null ? 0 : rarity.ordinal();
    }

    /**
     * Looks up a stat value by name (case-insensitive). Returns {@code null}
     * when the item has no such stat so the comparator puts it last.
     */
    protected static Double getStatValue(GameObject item, String statName) {
        if (!(item instanceof HasStats) || statName == null) {
            return null;
        }
        Collection<Stat> stats = ((HasStats) item).getStats();
        for (Stat stat : stats) {
            if (stat != null && stat.getName() != null && stat.getName().equalsIgnoreCase(statName)) {
                return stat.getValue();
            }
        }
        return null;
    }

}
