package dev.matswuuu.simulator.awakening;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.ResourceLayout;
import dev.matswuuu.simulator.element.donate.DonateModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.scroll.LazyVerticalScroll;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.util.Humanizer;
import dev.matswuuu.simulator.util.NumberUtils;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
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
import gg.cristalix.enginex.render.tooltip.custom.data.TooltipData;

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
    private final Toggle catalystToggle;
    private final Text probabilityText;
    private final Button buyButton;

    private final Map<String, List<IdentifiableGameObject>> items = new HashMap<>();
    private final Map<String, Integer> totalCount = new HashMap<>();
    private final Map<UUID, Double> probabilities = new HashMap<>();
    private List<String> categories = Collections.emptyList();
    private String machineId;
    private int playerRezonit;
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
                .setEmptyText(SimulatorI18n.of(SimulatorI18n.AWAKENING_EMPTY))
                .setElementSize(ITEM_SIZE)
                .setGrid(COLUMNS, ROWS)
                .setSpacing(8);
        scroll.setHasMoreData(this::hasMoreData);
        scroll.setTotalCount(() -> totalCount.getOrDefault(selectedCategory, 0));
        scroll.setLoadedCount(() -> getLoadedItemCount(selectedCategory));
        scroll.setLoadMore(this::load);

        Map<String, Comparator<GameObject>> filters = new LinkedHashMap<>();
        filters.put(SimulatorI18n.of(SimulatorI18n.AWAKENING_SORT_RARITY_ASC), HasRarityElement.RARITY_ASC_COMPARATOR);
        filters.put(SimulatorI18n.of(SimulatorI18n.AWAKENING_SORT_RARITY_DESC), HasRarityElement.RARITY_DESC_COMPARATOR);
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

        Text catalystText = new Text(SimulatorI18n.of(SimulatorI18n.AWAKENING_CATALYST_USE))
                .setTooltip(TooltipData.builder()
                        .linesArray(SimulatorI18n.of(SimulatorI18n.AWAKENING_CATALYST_TOOLTIP))
                        .autoSkip(300)
                        .build())
                .setOriginAndAlign(Relative.LEFT);
        this.catalystToggle = new Toggle()
                .setOriginAndAlign(Relative.RIGHT);
        catalystToggle.registerEvent(ToggleUpdateEvent.class, event -> {
            if (event.getStatus() == Toggle.Status.ON && catalyst == null) {
                Animation.stop(catalystToggle);
                catalystToggle.setOutlineColor(null);
                catalystToggle.setInteractive(true);
                catalystToggle.setStatusInstant(false, false);

                donateModal.load("awakening-protection-catalyst");
                donateModal.setOnSuccessPurchase(() -> {
                    this.catalyst = new AwakeningProtectionCatalyst();
                    catalystToggle.setStatusInstant(true);
                });
                donateModal.open();
            }
        });
        Container catalystContainer = new Container()
                .setSize(new V3(scroll.getSizeX(), 26))
                .addChild(catalystText, catalystToggle);

        this.probabilityText = new Text("")
                .setOriginAndAlign(Relative.LEFT);
        Container probabilityContainer = new Container()
                .setSize(new V3(scroll.getSizeX(), 20))
                .addChild(probabilityText);

        this.buyButton = new Button(SimulatorI18n.of(SimulatorI18n.AWAKENING_BUY_BUTTON))
                .setButtonColorInstant(AbstractMenu.SUCCESS_BUTTON);
        buyButton.registerEvent(ButtonLeftActionEvent.class, event -> sendAwakingRequest());

        VerticalLayout layout = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(topLayout, scroll, probabilityContainer, catalystContainer, buyButton);

        getRootElement()
                .addChild(layout);
        addModals(donateModal);
        setHeader(SimulatorI18n.of(SimulatorI18n.AWAKENING_TITLE));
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
        request.setMachineId(machineId);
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
                raiseError(SimulatorI18n.of(SimulatorI18n.COMMON_UNEXPECTED_ERROR));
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
            if (response.getProbabilities() != null) {
                probabilities.putAll(response.getProbabilities());
            }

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

    private void updateProbabilityText() {
        Double probability = selectedObject == null ? null : probabilities.get(selectedObject.getId());
        probabilityText.setValue(probability == null
                ? ""
                : "Шанс пробуждения: §a" + NumberUtils.formatPercent(probability) + "%");
    }

    private void updateButtonsState() {
        updateProbabilityText();
        buyButton.setSize(new V3(scroll.getSizeX(), 38));

        String prettyPrice = NumberUtils.prettyFormat(rezonitPrice);
        String rezonitUnit = SimulatorI18n.of(Humanizer.plural(
                rezonitPrice,
                SimulatorI18n.AWAKENING_REZONIT_ONE,
                SimulatorI18n.AWAKENING_REZONIT_FEW,
                SimulatorI18n.AWAKENING_REZONIT_MANY
        ));
        if (selectedObject == null) {
            buyButton.setText(SimulatorI18n.of(SimulatorI18n.AWAKENING_SELECT_OBJECT));
            buyButton.setActiveInstant(false);
            buyButton.setButtonColorInstant(AbstractMenu.DANGER_BUTTON);
        } else if (playerRezonit >= rezonitPrice) {
            buyButton.setText(SimulatorI18n.of(SimulatorI18n.AWAKENING_BUY_PRICE, prettyPrice, rezonitUnit));
            buyButton.setButtonColorInstant(AbstractMenu.SUCCESS_BUTTON);
            buyButton.setActiveInstant(true);
        } else {
            buyButton.setText(SimulatorI18n.of(SimulatorI18n.AWAKENING_INSUFFICIENT_REZONIT, prettyPrice, rezonitUnit));
            buyButton.setButtonColorInstant(AbstractMenu.DANGER_BUTTON);
            buyButton.setActiveInstant(false);
        }
    }

    private void reset() {
        items.clear();
        totalCount.clear();
        probabilities.clear();
        requestGeneration++;
        scroll.reset();
        selectedObject = null;
        selectedObjectElement = null;
        updateProbabilityText();
    }

    private void sendAwakingRequest() {
        if (playerRezonit < rezonitPrice) {
            donateModal.load("rezonit", rezonitPrice);
            donateModal.setOnSuccessPurchase(this::sendAwakingRequest);
            donateModal.open();
            return;
        }

        buyButton.setActiveInstant(false);

        AwakeningMenuPayload payload = new AwakeningMenuPayload();
        payload.setMachineId(machineId);
        payload.setItemId(selectedObject.getId());
        payload.setUseProtectionCatalyst(catalystToggle.getBooleanStatus());
        MessageService.get().sendJson(AwakeningMenuPayload.PURCHASE_REQUEST, payload);

        close();
    }

    public void open(String machineId,
                     Map<String, String> categories,
                     Collection<GameResource> balance,
                     int rezonitPrice,
                     AwakeningProtectionCatalyst catalyst) {
        this.machineId = machineId;
        this.categories = new ArrayList<>(categories.keySet());
        this.playerRezonit = balance.stream()
                .filter(resource -> resource.getName().equals("rezonit"))
                .findFirst()
                .map(resource -> resource.getQuantity().toInt())
                .orElse(0);
        this.rezonitPrice = rezonitPrice;
        this.catalyst = catalyst;

        resourceLayout.setResources(balance);
        catalystToggle.setStatusInstant(false);

        categorySwitcher.setNames(new ArrayList<>(categories.values()));
        categorySwitcher.setSelectedInstant(0, true);
        double sizeX = scroll.getSizeX() / categorySwitcher.getSwitcherElements().size();
        categorySwitcher.getSwitcherElements().forEach(element -> element.setSizeX(sizeX));
        categorySwitcher.setEnabled(categories.size() > 1);

        open();
        reset();
        scroll.manualLoading();
        updateButtonsState();
    }

}
