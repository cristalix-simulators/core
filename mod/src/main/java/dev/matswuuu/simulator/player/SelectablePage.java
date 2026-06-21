
package dev.matswuuu.simulator.player;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.confirmation.ConfirmEvent;
import dev.matswuuu.simulator.element.confirmation.ConfirmationElement;
import dev.matswuuu.simulator.element.confirmation.ConfirmationModal;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.player.inventory.DeleteItemsUpdatePayload;
import dev.matswuuu.simulator.player.inventory.RequestLoadItemsPayload;
import dev.matswuuu.simulator.player.inventory.SelectableItemUpdatePayload;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.AbstractButton;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.scrollview.type.LazyVerticalScrollView;
import gg.cristalix.enginex.event.HoverEvent;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.ButtonRightActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;
import lombok.Setter;
import org.lwjgl.input.Keyboard;

import java.util.*;
import java.util.stream.Collectors;

public abstract class SelectablePage<T extends GameObject> extends InventoryPage {

    protected final LazyVerticalScrollView<GridLayout> scroll;
    protected final Text emptyTextElement;
    protected final AbstractButton<?> deleteButton;

    private final List<T> items = new ArrayList<>();
    private final String pageId;
    @Setter
    private int maxSelected;
    @Setter
    private boolean selectionEnabled = true;
    private boolean deletionEnabled = true;
    @Setter
    private boolean lockEnabled = true;

    private int totalCount = -1;

    public SelectablePage(InventoryMenu menu, String pageId) {
        super(menu);
        this.pageId = pageId;

        this.iconElement = new PageIconElement(this);

        this.scroll = new LazyVerticalScrollView<>(GridLayout.class)
                .setSize(getSize().subtract(new V3(14, 0)));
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

        setLoadingEnabled(false);
        addChild(scroll, emptyTextElement, deleteButton);
    }

    private Button deleteButton() {
        ConfirmationElement confirmationElement = new ConfirmationElement();
        confirmationElement.setMessage("Вы уверены, что действительно хотите удалить?");
        confirmationElement.setCloseOnClick(true);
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
        });
        ConfirmationModal confirmationModal = new ConfirmationModal(confirmationElement);
        menu.addModal(confirmationModal);

        Button deleteButton = new Button("\uE3F8")
                .setButtonColor(ButtonColor.RED)
                .setSize(new V3(64, 64))
                .setPos(new V3(14 + 14, 14))
                .setOrigin(Relative.BOTTOM_LEFT)
                .setAlign(Relative.BOTTOM_RIGHT);
        deleteButton.registerEvent(ButtonLeftActionEvent.class, event -> confirmationModal.open());

        return deleteButton;
    }

    protected abstract List<T> sort(Collection<T> items);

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
        ).whenComplete((response, throwable) -> {
            if (throwable != null) {
                renderItems();
                LoggerUtils.error("Unexpected error while loading items", throwable);
                return;
            }

            if (offset > 0 && response.getCount() != totalCount) {
                reset();
                load(0);
                return;
            }

            this.totalCount = response.getCount();
            items.addAll((Collection<? extends T>) response.getItems());
            renderItems();
        });
    }

    private void reset() {
        items.clear();
        totalCount = -1;
        scroll.finishLoading();
        scroll.setEnabled(true);
        emptyTextElement.setEnabled(false);
    }

    private void sendUpdate(SelectableItemElement<T> element) {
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

    private void setSelected(SelectableItemElement<T> element, boolean selected) {
        if (selected) {
            long selectedElementsCount = scroll.getChildren(SelectableItemElement.class).stream()
                    .filter(SelectableItemElement::isSelected)
                    .count();
            if (selectedElementsCount >= maxSelected) {
                menu.raiseError(String.format("Выбрано максимальное количество: %s!", maxSelected));
                return;
            }
        }
        element.setSelected(selected);
        sendUpdate(element);
    }

    private void setLocked(SelectableItemElement<T> element, boolean locked) {
        element.setLocked(locked);
        sendUpdate(element);
    }

    private void setMarkedForDeletion(SelectableItemElement<T> element, boolean markedForDeletion) {
        element.setMarkedForDeletion(markedForDeletion);
        updateDeleteButton();
    }

    private void updateDeleteButton() {
        boolean deleteButtonEnabled = scroll.getChildren(SelectableItemElement.class).stream()
                .anyMatch(SelectableItemElement::isMarkedForDeletion);
        deleteButton.setEnabled(deleteButtonEnabled);
    }

    private SelectableItemElement<T> createItemElement(T item) {
        SelectableItemElement<T> element = new SelectableItemElement<>(this, item);
        element.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (isLockEnabled() && Keyboard.isKeyDown(Keyboard.KEY_LCONTROL)) {
                setLocked(element, !element.isLocked());
                return;
            }
            if (isSelectionEnabled()) {
                setSelected(element, !element.isSelected());
            }
        });
        element.registerEvent(ButtonRightActionEvent.class, event -> {
            if (isDeletionEnabled()) {
                setMarkedForDeletion(element, !element.isMarkedForDeletion());
            }
        });
        element.registerEvent(HoverEvent.class, event -> {
            if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) && event.isHover()) {
                if (isDeletionEnabled()) {
                    setMarkedForDeletion(element, !element.isMarkedForDeletion());
                }
            }
        });
        return element;
    }

    private void renderItems() {
        List<SelectableItemElement<T>> elements = sort(items).stream()
                .map(this::createItemElement)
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
        reset();
        scroll.manualLoading();
        updateDeleteButton();
    }

}
