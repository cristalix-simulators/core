package dev.matswuuu.simulator.awakening;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.ResourceLayout;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.donate.DonateModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.scroll.LazyVerticalScroll;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.util.Humanizer;
import dev.matswuuu.simulator.util.NumberUtils;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.selector.DropDownList;
import gg.cristalix.enginex.element.selector.Switcher;
import gg.cristalix.enginex.element.selector.Toggle;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.DropDownListSelectEvent;
import gg.cristalix.enginex.event.element.SwitcherUpdateEvent;
import gg.cristalix.enginex.event.element.ToggleUpdateEvent;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.*;
import java.util.stream.Collectors;

public class AwakeningMenu extends AbstractMenu {

    private static final V3 ITEM_SIZE = new V3(68, 68);
    private static final int COLUMNS = 7;
    private static final int ROWS = 4;

    private final DonateModal donateModal;
    private final ResourceLayout resourceLayout;
    private final LazyVerticalScroll scroll;
    private final Switcher categorySwitcher;
    private final Text warningText;
    private final Toggle catalystToggle;
    private final Button buyButton;
    private final Button buyDonateButton;

    private final Map<String, List<IdentifiableGameObject>> items = new HashMap<>();
    private final Map<String, Integer> totalCount = new HashMap<>();
    private List<String> categories = Collections.emptyList();
    private String machineId;
    private int rezonitPrice;
    private AwakeningProtectionCatalyst catalyst;

    private String selectedCategory;
    private IdentifiableGameObject selectedObject;
    private HasRarityElement selectedObjectElement;
    private Comparator<GameObject> activeItemComparator;
    private int requestGeneration;

    public AwakeningMenu() {
        this.donateModal = new DonateModal();

        this.resourceLayout = new ResourceLayout();
        resourceLayout.setPos(new V3(-14, 0))
                .setOriginAndAlign(Relative.RIGHT);

        this.scroll = new LazyVerticalScroll()
                .setEmptyText("Здесь будут Ваши предметы")
                .setElementSize(ITEM_SIZE)
                .setGrid(COLUMNS, ROWS)
                .setSpacing(8);
        scroll.setHasMoreData(this::hasMoreData);
        scroll.setTotalCount(() -> totalCount.getOrDefault(selectedCategory, 0));
        scroll.setLoadedCount(() -> getLoadedItemCount(selectedCategory));
        scroll.setLoadMore(this::load);

        Map<String, Comparator<GameObject>> filters = new LinkedHashMap<>();
        filters.put("\uE0BB Редкость", HasRarityElement.RARITY_ASC_COMPARATOR);
        filters.put("\uE0BA Редкость", HasRarityElement.RARITY_DESC_COMPARATOR);
        DropDownList filterList = new DropDownList(filters.keySet())
                .setSize(new V3(scroll.getSizeX(), 38))
                .setIgnoreSelectedElement(true);
        filterList.registerEvent(DropDownListSelectEvent.class, event -> {
            String name = event.getDropDownElement().getName();
            activeItemComparator = filters.get(name);
            renderItems();
        });
        filterList.setSelected(0, true, true);

        this.categorySwitcher = new Switcher("")
                .setSize(new V3(scroll.getSizeX(), 38));
        categorySwitcher.registerEvent(SwitcherUpdateEvent.class,
                event -> selectCategory(categories.get(event.getIndex())));

        VerticalLayout topLayout = new VerticalLayout()
                .setSpacing(10)
                .addChild(categorySwitcher, filterList);

        this.warningText = new Text("\uE311 §cВыберите нужный предмет");

        Text catalystText = new Text("Использовать защитный катализатор")
                .setTooltip("При неудачном пробуждении защитный катализатор потратится, защитив предмет от поломки")
                .setOriginAndAlign(Relative.LEFT);
        this.catalystToggle = new Toggle()
                .setOriginAndAlign(Relative.RIGHT);
        catalystToggle.registerEvent(ToggleUpdateEvent.class, event -> {
            if (catalystToggle.getBooleanStatus() && catalyst == null) {
                catalystToggle.setStatusInstant(false);
                donateModal.load("awakening-protection-catalyst");
                donateModal.setOnSuccessPurchase(() -> {
                    catalystToggle.setStatusInstant(true);
                    proceedPurchase();
                });
                donateModal.open();
            }
        });
        HorizontalLayout catalystRow = new HorizontalLayout()
                .setSpacing(10)
                .addChild(catalystText, catalystToggle);

        this.buyButton = new Button("За %s ядер пробуждения")
                .setButtonColorInstant(ButtonColor.GREEN);
        buyButton.registerEvent(ButtonLeftActionEvent.class, event -> proceedPurchase());
        this.buyDonateButton = new Button("За %s \uE03B")
                .setButtonColorInstant(ButtonColor.PURPLE);
        buyDonateButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            donateModal.load("rezonit", rezonitPrice);
            donateModal.setOnSuccessPurchase(this::proceedPurchase);
            donateModal.open();
        });
        HorizontalLayout buttonLayout = new HorizontalLayout()
                .setSpacing(10)
                .addChild(buyButton, buyDonateButton);

        VerticalLayout layout = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(topLayout, scroll, warningText, catalystRow, buttonLayout);

        getRootElement()
                .addChild(layout);
        addModals(donateModal);
        setHeader("Пробудитель");
    }

    @Override
    public void setHeader(String title) {
        super.setHeader(title);
        header.getBackgroundCarved().addChild(resourceLayout);
    }

    private boolean hasMoreData() {
        int total = totalCount.getOrDefault(selectedCategory, -1);
        int loaded = getLoadedItemCount(selectedCategory);
        return total == -1 || total > loaded;
    }

    private int getLoadedItemCount(String category) {
        return items.getOrDefault(category, Collections.emptyList()).size();
    }

    private void selectCategory(String category) {
        if (Objects.equals(selectedCategory, category)) {
            return;
        }

        selectedCategory = category;
        requestGeneration++;
        scroll.finishLoading();

        renderItems();
    }

    private void load(int offset) {
        scroll.prepareLoading();

        String category = selectedCategory;
        int generation = requestGeneration;
        AwakeningMenuPayload request = new AwakeningMenuPayload();
        request.setCategory(category);
        request.setOffset(offset);
        MessageService.get().sendAndAwait(
                AwakeningMenuPayload.REQUEST_ITEMS,
                request,
                AwakeningMenuPayload.RESPONSE_ITEMS,
                AwakeningMenuPayload.class
        ).whenComplete((response, throwable) -> {
            if (generation != requestGeneration || !Objects.equals(category, selectedCategory)) {
                return;
            }

            if (throwable != null) {
                renderItems();
                raiseError("§cПроизошла непредвиденная ошибка");
                LoggerUtils.error("Unexpected error while loading items", throwable);
                return;
            }

            int newTotalCount = response.getTotalCount().getOrDefault(category, 0);
            int oldTotalCount = totalCount.getOrDefault(category, 0);
            if (offset > 0 && newTotalCount != oldTotalCount) {
                reset();
                scroll.manualLoading();
                return;
            }

            this.totalCount.putAll(response.getTotalCount());
            response.getItems().forEach((key, value) ->
                    items.computeIfAbsent(key, k -> new ArrayList<>()).addAll(value));

            renderItems();
        });
    }

    private HasRarityElement createElement(IdentifiableGameObject item) {
        HasRarityElement element = new HasRarityElement()
                .setItem((HasRarity) item)
                .setLeverMode(true);
        element.registerEvent(MouseLeftClickEvent.class, event -> {
            if (selectedObject == item) {
                selectedObject = null;
                selectedObjectElement = null;
                element.setSelected(false);
            } else {
                if (selectedObjectElement != null) {
                    selectedObjectElement.setSelected(false);
                }
                selectedObject = item;
                selectedObjectElement = element;
                element.setSelected(true);
            }

            updateButtonsState();
        });
        return element;
    }

    private void renderItems() {
        if (activeItemComparator == null) return;
        List<AbstractElement<?>> elements = items.getOrDefault(selectedCategory, Collections.emptyList()).stream()
                .sorted(activeItemComparator)
                .map(this::createElement)
                .collect(Collectors.toList());
        scroll.renderLoadedChildren(elements);
        updateState();
    }

    private void updateState() {
        boolean hasMoreData = hasMoreData();
        boolean empty = getLoadedItemCount(selectedCategory) == 0
                && totalCount.containsKey(selectedCategory)
                && !hasMoreData;
        scroll.updateLazyState(hasMoreData, empty);
    }

    private void updateButtonsState() {
        boolean buttonActive = selectedObject != null;
        warningText.setEnabled(!buttonActive);
        buyButton.setActiveInstant(buttonActive);
        buyDonateButton.setActiveInstant(buttonActive);

        double buttonX = (scroll.getSizeX() - 10) / 2;
        buyButton.setSize(new V3(buttonX, 38));
        buyDonateButton.setSize(new V3(buttonX, 38));

        buyButton.setText(String.format("За %s %s",
                NumberUtils.prettyFormat(rezonitPrice),
                Humanizer.plural(rezonitPrice, "резонит", "резонита", "резонита")));
        buyDonateButton.setText(String.format("За %s ",
                NumberUtils.formatPrice("\uE03B", donateModal.getPrice(), donateModal.getDiscount())));
    }

    private void reset() {
        items.clear();
        totalCount.clear();
        requestGeneration++;
        scroll.reset();
        selectedObject = null;
    }

    private void proceedPurchase() {
        close();
        AwakeningMenuPayload payload = new AwakeningMenuPayload();
        payload.setMachineId(machineId);
        payload.setItemId(selectedObject.getId());
        payload.setUseProtectionCatalyst(catalystToggle.getBooleanStatus());
        MessageService.get().sendAndAwait(
                AwakeningMenuPayload.PURCHASE_REQUEST,
                payload,
                AwakeningMenuPayload.PURCHASE_RESPONSE,
                AwakeningMenuPayload.class
        ).whenComplete((response, throwable) -> {
            if (throwable != null) {
                ((AbstractMenu) getScreen()).raiseError("§cПроизошла непредвиденная ошибка");
                LoggerUtils.error("Unexpected error while awakening", throwable);
                return;
            }

            String errorMessage = response.getErrorMessage();
            if (errorMessage == null || errorMessage.isEmpty()) {
                close();
            } else {
                raiseError(errorMessage);
            }
        });
    }

    public void open(String machineId,
                     Map<String, String> categories,
                     Collection<GameResource> balance,
                     int rezonitPrice,
                     AwakeningProtectionCatalyst catalyst) {
        this.machineId = machineId;
        this.categories = new ArrayList<>(categories.keySet());
        this.rezonitPrice = rezonitPrice;
        this.catalyst = catalyst;

        catalystToggle.setStatusInstant(false);

        resourceLayout.setResources(balance);

        categorySwitcher.setNames(new ArrayList<>(categories.values()));
        categorySwitcher.setSelectedInstant(0, true);
        double sizeX = scroll.getSizeX() / categorySwitcher.getSwitcherElements().size();
        categorySwitcher.getSwitcherElements().forEach(element -> element.setSizeX(sizeX));
        categorySwitcher.setEnabled(categories.size() > 1);

        open();
        reset();
        scroll.manualLoading();
        updateButtonsState();
        donateModal.load("rezonit", rezonitPrice).thenAccept(response -> updateButtonsState());
    }

}
