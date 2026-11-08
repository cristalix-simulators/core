package dev.matswuuu.simulator.shop;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.menu.MenuService;
import dev.matswuuu.simulator.requirement.config.BuyShopProductRequirement;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.requirement.listener.RequirementListener;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.guide.GuideRequirementContext;
import dev.matswuuu.simulator.shop.config.ShopCategoryDefinition;
import dev.matswuuu.simulator.shop.config.ShopConfig;
import dev.matswuuu.simulator.shop.config.ShopDefinition;
import dev.matswuuu.simulator.shop.config.ShopProductDefinition;
import dev.matswuuu.simulator.shop.handler.ShopHandler;
import dev.matswuuu.simulator.visual.display.text.TextDisplay;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public class ShopService {

    private final Set<ShopHandler<?>> shopHandlers = new HashSet<>();
    private final Map<String, Shop> shops = new HashMap<>();
    /**
     * Countable items that pay for products, by name. Prices and balances still travel as
     * {@link GameResource}s, so anything named here is paid from the item's quantity instead.
     */
    private final Map<String, GameObject> itemCurrencies = new HashMap<>();
    private final GameObjectService gameObjectService;
    private final SimulatorPlayerService<?> playerService;
    private final RequirementService requirementService;

    public ShopService(GameObjectService gameObjectService,
                       SimulatorPlayerService<?> playerService,
                       ConfigSupplier<ShopConfig> shopConfig,
                       RequirementService requirementService) {
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
        this.requirementService = requirementService;
        shopConfig.onReload(_ -> {
            shops.clear();
            itemCurrencies.clear();
        }, this::init);
    }

    public void init(ShopConfig shopConfig) {
        for (ShopDefinition shopDefinition : shopConfig.getShops()) {
            Shop shop = new Shop();
            shop.setId(shopDefinition.getId());
            shop.setDisplayName(shopDefinition.getDisplayName());
            shop.setPaymentResources(shopDefinition.getPaymentResources());
            List<ShopCategory> categories = new ArrayList<>();
            shop.setCategories(categories);

            shops.put(shop.getId(), shop);

            for (String paymentName : shopDefinition.getPaymentResources()) {
                if (!itemCurrencies.containsKey(paymentName) && gameObjectService.hasDefinition(paymentName)) {
                    GameObject currency = gameObjectService.create(paymentName);
                    if (isItemCurrency(currency)) {
                        itemCurrencies.put(paymentName, currency);
                    }
                }
            }

            for (ShopCategoryDefinition categoryDefinition : shopDefinition.getCategories()) {
                ShopCategory shopCategory = new ShopCategory();
                categories.add(shopCategory);

                shopCategory.setDisplayName(categoryDefinition.getDisplayName());
                List<ShopProduct> products = new ArrayList<>();
                shopCategory.setProducts(products);

                for (ShopProductDefinition productDefinition : categoryDefinition.getProducts()) {
                    ShopProduct shopProduct = new ShopProduct();
                    products.add(shopProduct);

                    GameObject gameObject = gameObjectService.create(productDefinition.getName());
                    shopProduct.setGameObject(gameObject);
                    shopProduct.setQuantity(productDefinition.getQuantity());
                    shopProduct.setLimit(productDefinition.getLimit());
                    Set<GameResource> resourcePrice = productDefinition.getPrice().entrySet().stream()
                            .map(e -> createPrice(e.getKey(), new BigNumber(e.getValue())))
                            .collect(Collectors.toSet());
                    shopProduct.setResourcePrice(resourcePrice);
                }
            }
        }
    }

    public void registerShopHandler(ShopHandler<?> shopHandler) {
        shopHandlers.add(shopHandler);
    }

    public Optional<Shop> getShop(String shopId) {
        return Optional.ofNullable(shops.get(shopId));
    }

    public Collection<Shop> getShops() {
        return Collections.unmodifiableCollection(shops.values());
    }

    public CompletableFuture<String> buy(SimulatorPlayer simulatorPlayer,
                                         Shop shop,
                                         ShopProduct product) {
        return buy(simulatorPlayer, shop, product, new BigNumber(1));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public CompletableFuture<String> buy(SimulatorPlayer simulatorPlayer,
                                         Shop shop,
                                         ShopProduct product,
                                         BigNumber amount) {
        if (amount == null || amount.lessThan(1)) {
            return CompletableFuture.completedFuture(SimulatorI18n.of(SimulatorI18n.SHOP_INVALID_QUANTITY));
        }

        GameObject gameObject = product.getGameObject();
        String productId = PlayerShopStore.key(shop.getId(), gameObject.getName());
        BigNumber bought = simulatorPlayer.getShopStore().getBought(productId);
        BigNumber totalQuantity = product.getQuantity().multiply(amount);
        if (product.isLimitExceeded(bought, totalQuantity)) {
            return CompletableFuture.completedFuture(SimulatorI18n.of(SimulatorI18n.SHOP_LIMIT_REACHED));
        }

        ShopHandler shopHandler = getShopHandler(simulatorPlayer, product);
        PurchaseStatus purchaseStatus = shopHandler.canPurchase(simulatorPlayer, product, amount);
        if (!purchaseStatus.allow()) {
            return CompletableFuture.completedFuture(purchaseStatus.errorMessage());
        }

        Collection<GameResource> totalPrice = scaleResourcePrice(product.getResourcePrice(), amount);
        Collection<GameResource> resourcePrice = totalPrice.stream()
                .filter(price -> !itemCurrencies.containsKey(price.getName()))
                .toList();
        Collection<GameResource> itemPrice = totalPrice.stream()
                .filter(price -> itemCurrencies.containsKey(price.getName()))
                .toList();
        if (!playerService.hasEnoughItems(simulatorPlayer, resourcePrice)
                || !hasEnoughItemCurrency(simulatorPlayer, itemPrice)) {
            return CompletableFuture.completedFuture(SimulatorI18n.of(SimulatorI18n.COMMON_INSUFFICIENT_RESOURCES));
        }

        if (!shopHandler.proceedPurchase(simulatorPlayer, product, amount)) {
            return CompletableFuture.completedFuture(SimulatorI18n.of(SimulatorI18n.SHOP_PURCHASE_FAILED));
        }

        simulatorPlayer.getShopStore().addBought(productId, totalQuantity);
        playerService.takeItems(simulatorPlayer, resourcePrice);
        takeItemCurrency(simulatorPlayer, itemPrice);

        requirementService.callListeners(
                simulatorPlayer,
                BuyShopProductRequirement.class,
                new RequirementListener.Context(Map.of(
                        BuyShopProductRequirement.SHOP_NAME, shop.getId(),
                        BuyShopProductRequirement.PRODUCT_ID, gameObject.getName(),
                        BuyShopProductRequirement.QUANTITY, totalQuantity)
                )
        );

        NotificationService.success(simulatorPlayer,
                SimulatorI18n.SHOP_PURCHASE_SUCCESS, gameObject.getDisplayName());
        return CompletableFuture.completedFuture("");
    }

    public BigNumber getMaxQuantity(SimulatorPlayer simulatorPlayer,
                                    Collection<GameResource> playerResources,
                                    ShopProduct product,
                                    BigNumber boughtQuantity) {
        BigNumber max = null;

        for (GameResource priceResource : product.getResourcePrice()) {
            GameResource resource = playerResources.stream()
                    .filter(candidate -> Objects.equals(candidate.getName(), priceResource.getName()))
                    .findFirst()
                    .orElse(null);
            if (resource == null) return BigNumber.ZERO;

            BigNumber affordable = resource.getValue()
                    .divide(priceResource.getValue())
                    .floor();
            max = min(max, affordable);
        }

        BigNumber quantity = product.getQuantity();
        BigNumber limit = product.getLimit();
        if (limit != null && limit.greaterThan(0)) {
            BigNumber bought = boughtQuantity == null ? BigNumber.ZERO : boughtQuantity;
            max = min(max, byQuantity(limit.subtract(bought), quantity));
        }

        GameObject gameObject = product.getGameObject();
        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        // Resources are credited past the inventory, so only stored items are capped by its limits
        if (!(gameObject instanceof GameResource)
                && !inventory.getUnlimitedItems().contains(gameObject.getName())) {
            long freeSpace = inventory.getLimit(gameObject) - inventory.countItem(gameObject);
            max = min(max, byQuantity(new BigNumber(freeSpace), quantity));
        }

        return max == null ? BigNumber.ZERO : max;
    }

    private BigNumber byQuantity(BigNumber available, BigNumber quantity) {
        BigNumber amount = quantity != null && quantity.greaterThan(0)
                ? available.divide(quantity).floor()
                : available;
        return amount.lessThan(0) ? BigNumber.ZERO : amount;
    }

    private BigNumber min(BigNumber current, BigNumber candidate) {
        return current == null || candidate.lessThan(current) ? candidate : current;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public ShopHandler getShopHandler(SimulatorPlayer simulatorPlayer, ShopProduct product) {
        return shopHandlers.stream()
                .filter(handler -> ((ShopHandler) handler).supports(simulatorPlayer, product))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "No shop handler found for %s".formatted(product.getGameObject().getName())));
    }

    /**
     * @return what the player can pay the shop with: their {@link GameResource}s listed in its payment
     * resources, plus every countable item listed there, at the quantity they hold (zero if none)
     */
    public Set<GameResource> getBalance(SimulatorPlayer simulatorPlayer, Shop shop) {
        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        Set<GameResource> balance = inventory.getItems(GameResource.class).stream()
                .filter(resource -> shop.getPaymentResources().contains(resource.getName()))
                .filter(resource -> !itemCurrencies.containsKey(resource.getName()))
                .collect(Collectors.toSet());
        for (String paymentName : shop.getPaymentResources()) {
            GameObject currency = itemCurrencies.get(paymentName);
            if (currency != null) {
                balance.add(toResource(currency, getItemCurrency(inventory, paymentName)
                        .map(CountableItem::getQuantity)
                        .orElse(BigNumber.ZERO)));
            }
        }
        return balance;
    }

    private GameResource createPrice(String name, BigNumber value) {
        GameObject currency = gameObjectService.create(name);
        if (currency instanceof GameResource resource) {
            resource.setValue(value);
            return resource;
        }
        if (!isItemCurrency(currency)) {
            throw new IllegalStateException(
                    "Shop price %s is neither a resource nor a countable item".formatted(name));
        }

        itemCurrencies.put(name, currency);
        return toResource(currency, value);
    }

    private boolean isItemCurrency(GameObject gameObject) {
        return !(gameObject instanceof GameResource) && gameObject instanceof CountableItem;
    }

    /**
     * The client reads prices and balances as resources, so an item currency is sent as a resource
     * carrying the item's name, texts, texture and the given quantity.
     */
    private GameResource toResource(GameObject item, BigNumber value) {
        GameResource resource = new GameResource();
        resource.setName(item.getName());
        resource.setDisplayName(item.getDisplayName());
        resource.setDescription(item.getDescription());
        if (item.getDisplay() instanceof TextureDisplay textureDisplay) {
            resource.setTextureDisplay(textureDisplay);
        }
        resource.setTextDisplay(new TextDisplay());
        resource.setValue(value);
        return resource;
    }

    @SuppressWarnings("unchecked")
    private <T extends GameObject & CountableItem> Optional<T> getItemCurrency(SimulatorPlayerInventory inventory,
                                                                               String name) {
        return inventory.getItem(name)
                .filter(item -> item instanceof CountableItem && !(item instanceof GameResource))
                .map(item -> (T) item);
    }

    private boolean hasEnoughItemCurrency(SimulatorPlayer simulatorPlayer, Collection<GameResource> prices) {
        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        for (GameResource price : prices) {
            BigNumber quantity = getItemCurrency(inventory, price.getName())
                    .map(CountableItem::getQuantity)
                    .orElse(BigNumber.ZERO);
            if (quantity.lessThan(price.getValue())) return false;
        }
        return true;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private void takeItemCurrency(SimulatorPlayer simulatorPlayer, Collection<GameResource> prices) {
        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        for (GameResource price : prices) {
            getItemCurrency(inventory, price.getName()).ifPresent(item ->
                    ((SimulatorPlayerService) playerService).takeItem(simulatorPlayer, item, price.getValue()));
        }
    }

    private Collection<GameResource> scaleResourcePrice(Set<GameResource> resourcePrice, BigNumber amount) {
        return resourcePrice.stream()
                .map(price -> {
                    GameResource scaled = new GameResource();
                    scaled.setName(price.getName());
                    scaled.setValue(price.getValue().multiply(amount));
                    return scaled;
                })
                .collect(Collectors.toSet());
    }

}
