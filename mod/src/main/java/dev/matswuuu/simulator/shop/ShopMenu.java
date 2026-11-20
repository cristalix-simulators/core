package dev.matswuuu.simulator.shop;

import dev.matswuuu.simulator.element.ResourceLayout;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.tutorial.hint.UIHintElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.LazyVerticalScrollView;
import gg.cristalix.enginex.element.selector.Switcher;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.SwitcherUpdateEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

import java.util.*;
import java.util.stream.Collectors;

public class ShopMenu extends AbstractMenu {

    private static final double LEFT_WIDTH = 776;
    private static final int PRODUCT_ROWS = 5;
    private static final int PRODUCT_BATCH_SIZE = PRODUCT_ROWS * 2;
    private final Map<String, ShopInfoElement> infoElements = new HashMap<>();

    @Getter
    private Shop shop;

    private Switcher categorySwitcher;
    @Getter
    private LazyVerticalScrollView<GridLayout> productScroll;
    private List<ShopProduct> products = Collections.emptyList();
    @Getter
    private int loadedProductsCount;
    private final ResourceLayout balanceLayout;

    private final VerticalLayout leftBlock;
    private final Container rightBlockWrapper;

    private final UIHintElement balanceHint;
    private final UIHintElement productsHint;

    private List<GameObject> balance = Collections.emptyList();
    private Map<String, BigNumber> boughtProducts = Collections.emptyMap();
    private Map<String, BigNumber> maxQuantities = Collections.emptyMap();
    @Getter
    private ShopProductElement selectedElement;

    public ShopMenu() {
        this.rightBlockWrapper = new Container()
                .setSize(ShopInfoElement.SIZE);

        VerticalLayout rightLayout = new VerticalLayout()
                .setInset(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR);
        this.leftBlock = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR);

        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(14)
                .addChild(leftBlock, rightLayout);

        this.balanceLayout = new ResourceLayout();
        balanceLayout.setPos(new V3(-14, 0))
                .setOriginAndAlign(Relative.RIGHT);

        getRootElement()
                .addChild(layout);

        this.balanceHint = new UIHintElement("balance", balanceLayout)
                .setText(SimulatorI18n.of(SimulatorI18n.SHOP_TUTORIAL_BALANCE))
                .setTextOriginAndAlign(Relative.BOTTOM, Relative.TOP);
        this.productsHint = new UIHintElement("products")
                .setText(SimulatorI18n.of(SimulatorI18n.SHOP_TUTORIAL_PRODUCTS))
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);
        UIHintElement infoHint = new UIHintElement("info", rightBlockWrapper)
                .setText(SimulatorI18n.of(SimulatorI18n.SHOP_TUTORIAL_INFO))
                .setTextOriginAndAlign(Relative.LEFT, Relative.RIGHT);
        rightLayout.addChild(infoHint);

        TutorialSequence tutorialSequence = new TutorialSequence("shop-menu");
        tutorialSequence.addHint(balanceHint, productsHint, infoHint);
        setInfoSequence(tutorialSequence);
        addTutorialSequence(tutorialSequence);
    }

    @Override
    public void setHeader(String title) {
        super.setHeader(title);
        header.getBackgroundCarved().addChild(balanceHint);
    }

    public void registerInfoElement(String type, ShopInfoElement infoElement) {
        infoElements.put(type, infoElement);
    }

    public void setShop(Shop shop) {
        this.shop = shop;
        rebuildLeftBlock();
        setHeader(shop.getDisplayName());
    }

    private void rebuildLeftBlock() {
        List<String> categories = shop.getCategories().stream()
                .map(ShopCategory::getDisplayName)
                .collect(Collectors.toList());
        categorySwitcher = new Switcher(categories)
                .setSize(new V3(LEFT_WIDTH, 38))
                .setEnabled(categories.size() > 1);
        double sizeX = categorySwitcher.getSizeX() / categorySwitcher.getSwitcherElements().size();
        categorySwitcher.getSwitcherElements().forEach(element -> element.setSizeX(sizeX));

        productScroll = new LazyVerticalScrollView<>(GridLayout.class)
                .setSize(new V3(LEFT_WIDTH - 14, getProductScrollHeight()));
        productScroll.getHandle()
                .setColor(AbstractMenu.SCROLL_HANDLE);
        productScroll.getBar()
                .setColor(AbstractMenu.SCROLL_BAR);
        productScroll.getLayout()
                .setColumns(1)
                .setRows(PRODUCT_ROWS)
                .setSpacing(8);
        productScroll.setHasMoreData(() -> {
            boolean has = hasMoreProducts();
            productScroll.getLoadingElement().setEnabled(has);
            return has;
        });
        productScroll.setOnLoadMore(this::loadProducts);

        productsHint.setTarget(new Wrapper(productScroll));

        categorySwitcher.registerEvent(SwitcherUpdateEvent.class, event -> {
            ShopCategory category = shop.getCategories().get(event.getIndex());
            resetProducts(category.getProducts());
            productScroll.manualLoading();

            productScroll.getChildren(ShopProductElement.class).stream()
                    .findFirst()
                    .ifPresent(this::setSelectedElement);
        });
        categorySwitcher.setSelectedInstant(0, true);

        leftBlock.clearChildren();
        leftBlock.addChild(categorySwitcher, productsHint);
    }

    private double getProductScrollHeight() {
        return 526 + (categorySwitcher.isEnabled() ? 0 : 38 + 14);
    }

    private boolean hasMoreProducts() {
        return loadedProductsCount < products.size();
    }

    private void resetProducts(List<ShopProduct> categoryProducts) {
        products = categoryProducts == null ? Collections.emptyList() : categoryProducts;
        loadedProductsCount = 0;
        productScroll.clearChildren();
        productScroll.finishLoading();
        productScroll.setScrollProgress(0);
    }

    private void loadProducts() {
        int toIndex = Math.min(loadedProductsCount + PRODUCT_BATCH_SIZE, products.size());
        List<ShopProductElement> batch = new ArrayList<>(toIndex - loadedProductsCount);
        for (ShopProduct product : products.subList(loadedProductsCount, toIndex)) {
            batch.add(createProductElement(product));
        }
        loadedProductsCount = toIndex;

        productScroll.onBatchReceived(batch);
        productScroll.getLoadingElement().setEnabled(hasMoreProducts());
        loadUntilScrollable(!batch.isEmpty());
    }

    /**
     * The lazy scroll view only requests the next batch from a scroll event, and
     * {@code tryLoadMore()} bails out while the content is not scrollable yet, so keep
     * loading batches until the content overflows the viewport or the products run out.
     */
    private void loadUntilScrollable(boolean batchNotEmpty) {
        if (!batchNotEmpty || !hasMoreProducts() || productScroll.isLoading()) return;
        if (productScroll.getLayout().getSize().getY() > productScroll.getSize().getY()) return;
        productScroll.loadNextBatch();
    }

    /**
     * Loads product batches until at least {@code count} products of the current category
     * are rendered or the category runs out of products.
     */
    public void ensureProductsLoaded(int count) {
        while (loadedProductsCount < count && hasMoreProducts() && !productScroll.isLoading()) {
            productScroll.loadNextBatch();
        }
    }

    private ShopProductElement createProductElement(ShopProduct product) {
        ShopProductElement element = new ShopProductElement(product);
        GridLayout productLayout = productScroll.getLayout();
        int rows = productLayout.getRows();
        element.setSize(new V3(
                LEFT_WIDTH - 14,
                (getProductScrollHeight() - (rows - 1) * productLayout.getVerticalSpacing()) / rows
        ));
        element.registerEvent(ButtonLeftActionEvent.class, event -> setSelectedElement(element));
        element.updateState(getBalance());
        return element;
    }

    private void setSelectedElement(ShopProductElement element) {
        if (selectedElement != null) {
            selectedElement.setActiveInstant(true);
        }
        selectedElement = element;
        selectedElement.setActiveInstant(false);

        ShopProduct product = element.getProduct();
        GameObject gameObject = product.getGameObject();
        String type = GameObject.REGISTRY.getSubtype(gameObject.getClass());

        ShopInfoElement rightBlock = infoElements.getOrDefault(type, new BaseShopInfoElement());
        rightBlock.setShop(shop);
        rightBlock.select(product);
        rightBlock.updateState(getBalance(), product, getBought(product), getMaxQuantity(product));

        rightBlockWrapper.clearChildren();
        rightBlockWrapper.addChild(rightBlock);
    }

    public void setSelected(String gameObjectName) {
        for (int i = 0; i < products.size(); i++) {
            if (products.get(i).getGameObject().getName().equals(gameObjectName)) {
                ensureProductsLoaded(i + 1);
                break;
            }
        }

        productScroll.getChildren(ShopProductElement.class).stream()
                .filter(element -> element.getProduct().getGameObject().getName().equals(gameObjectName))
                .findFirst()
                .ifPresent(this::setSelectedElement);
    }

    public <T extends GameObject & CountableItem> void updateBalance(List<T> balance) {
        updateBalance(balance, boughtProducts, maxQuantities);
    }

    @SuppressWarnings("unchecked")
    public <T extends GameObject & CountableItem> void updateBalance(List<T> balance,
                                                                     Map<String, BigNumber> boughtProducts,
                                                                     Map<String, BigNumber> maxQuantities) {
        this.balance = balance == null ? Collections.emptyList() : (List<GameObject>) (List<?>) balance;
        this.boughtProducts = boughtProducts == null ? Collections.emptyMap() : boughtProducts;
        this.maxQuantities = maxQuantities == null ? Collections.emptyMap() : maxQuantities;

        balanceLayout.setResources(getBalance().stream()
                .filter(item -> item instanceof GameResource)
                .collect(Collectors.toList()));

        for (ShopProductElement productElement : productScroll.getChildren(ShopProductElement.class)) {
            productElement.updateState(getBalance());
        }
        setSelectedElement(selectedElement);
    }

    @SuppressWarnings("unchecked")
    private <T extends GameObject & CountableItem> List<T> getBalance() {
        return (List<T>) (List<?>) balance;
    }

    private BigNumber getBought(ShopProduct product) {
        return getProductValue(boughtProducts, product);
    }

    private BigNumber getMaxQuantity(ShopProduct product) {
        return getProductValue(maxQuantities, product);
    }

    private BigNumber getProductValue(Map<String, BigNumber> values, ShopProduct product) {
        if (shop == null || product == null || product.getGameObject() == null) {
            return BigNumber.ZERO;
        }

        BigNumber value = values.get(shop.getId() + ":" + product.getGameObject().getName());
        return value == null ? BigNumber.ZERO : value;
    }

}
