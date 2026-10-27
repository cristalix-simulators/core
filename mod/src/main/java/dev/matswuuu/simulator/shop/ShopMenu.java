package dev.matswuuu.simulator.shop;

import dev.matswuuu.simulator.element.ResourceLayout;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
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
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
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
    private final Map<String, ShopInfoElement> infoElements = new HashMap<>();

    @Getter
    private Shop shop;

    private Switcher categorySwitcher;
    @Getter
    private VerticalScrollView<GridLayout> productScroll;
    private ResourceLayout balanceLayout;

    private final VerticalLayout leftBlock;
    private final Container rightBlockWrapper;
    private ShopInfoElement rightBlock;

    private UIHintElement balanceHint;
    private UIHintElement productsHint;
    private UIHintElement infoHint;

    private Collection<GameResource> playerResources = Collections.emptyList();
    private Map<String, BigNumber> boughtProducts = Collections.emptyMap();
    private Map<String, BigNumber> maxQuantities = Collections.emptyMap();
    @Getter
    private ShopProductElement selectedElement;

    public ShopMenu() {
        this.rightBlockWrapper = new Container()
                .setSize(ShopInfoElement.SIZE);
        this.infoHint = new UIHintElement("info", rightBlockWrapper)
                .setText(SimulatorI18n.of(SimulatorI18n.SHOP_TUTORIAL_INFO))
                .setTextOriginAndAlign(Relative.LEFT, Relative.RIGHT);

        VerticalLayout rightLayout = new VerticalLayout()
                .setInset(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(infoHint);
        this.leftBlock = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR);

        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(14)
                .addChild(leftBlock, rightLayout);

        TutorialSequence tutorialSequence = new TutorialSequence("shop-menu");
        setInfoSequence(tutorialSequence);
        addTutorialSequence(tutorialSequence);

        getRootElement()
                .addChild(layout);
    }

    @Override
    public void setHeader(String title) {
        super.setHeader(title);

        this.balanceLayout = new ResourceLayout();
        balanceLayout.setPos(new V3(-14, 0))
                .setOriginAndAlign(Relative.RIGHT);

        this.balanceHint = new UIHintElement("balance", balanceLayout)
                .setText(SimulatorI18n.of(SimulatorI18n.SHOP_TUTORIAL_BALANCE))
                .setTextOriginAndAlign(Relative.BOTTOM, Relative.TOP);
        header.getBackgroundCarved().addChild(balanceHint);
    }

    public void registerInfoElement(String type, ShopInfoElement infoElement) {
        infoElements.put(type, infoElement);
    }

    public void setShop(Shop shop) {
        this.shop = shop;
        rebuildLeftBlock();
        setHeader(shop.getDisplayName());
        infoSequence.clearHints();
        infoSequence.addHint(balanceHint, productsHint, infoHint);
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

        productScroll = new VerticalScrollView<>(GridLayout.class)
                .setSize(new V3(LEFT_WIDTH - 14, 526 + (categorySwitcher.isEnabled() ? 0 : 38 + 14)));
        productScroll.getHandle()
                .setColor(AbstractMenu.SCROLL_HANDLE);
        productScroll.getBar()
                .setColor(AbstractMenu.SCROLL_BAR);
        productScroll.getLayout()
                .setColumns(1)
                .setRows(5)
                .setSpacing(8);

        this.productsHint = new UIHintElement("products", new Wrapper(productScroll))
                .setText(SimulatorI18n.of(SimulatorI18n.SHOP_TUTORIAL_PRODUCTS))
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);

        categorySwitcher.registerEvent(SwitcherUpdateEvent.class, event -> {
            productScroll.clearChildren();
            ShopCategory category = shop.getCategories().get(event.getIndex());
            for (ShopProduct product : category.getProducts()) {
                productScroll.addChild(createProductElement(product));
            }
            setSelectedElement((ShopProductElement) productScroll.getChild(0));
        });
        categorySwitcher.setSelected(0, true);

        leftBlock.clearChildren();
        leftBlock.addChild(categorySwitcher, productsHint);
    }

    private ShopProductElement createProductElement(ShopProduct product) {
        ShopProductElement element = new ShopProductElement(product);
        GridLayout productLayout = productScroll.getLayout();
        int rows = productLayout.getRows();
        element.setSize(new V3(
                LEFT_WIDTH - 14,
                (526 + (categorySwitcher.isEnabled() ? 0 : 38 + 14) - (rows - 1) * productLayout.getVerticalSpacing()) / rows
        ));
        element.registerEvent(ButtonLeftActionEvent.class, event -> setSelectedElement(element));
        element.updateState(playerResources);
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

        this.rightBlock = infoElements.getOrDefault(type, new BaseShopInfoElement());
        rightBlock.setShop(shop);
        rightBlock.select(product);
        rightBlock.updateState(playerResources, product, getBought(product), getMaxQuantity(product));

        rightBlockWrapper.clearChildren();
        rightBlockWrapper.addChild(rightBlock);
    }

    public void setSelected(String gameObjectName) {
        productScroll.getChildren(ShopProductElement.class).stream()
                .filter(element -> element.getProduct().getGameObject().getName().equals(gameObjectName))
                .findFirst()
                .ifPresent(this::setSelectedElement);
    }

    public void updateBalance(Collection<GameResource> balance) {
        updateBalance(balance, boughtProducts, maxQuantities);
    }

    public void updateBalance(Collection<GameResource> balance,
                              Map<String, BigNumber> boughtProducts,
                              Map<String, BigNumber> maxQuantities) {
        this.playerResources = balance;
        this.boughtProducts = boughtProducts == null ? Collections.emptyMap() : boughtProducts;
        this.maxQuantities = maxQuantities == null ? Collections.emptyMap() : maxQuantities;
        balanceLayout.setResources(balance);
        for (ShopProductElement productElement : productScroll.getChildren(ShopProductElement.class)) {
            productElement.updateState(balance);
        }
        setSelectedElement(selectedElement);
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
