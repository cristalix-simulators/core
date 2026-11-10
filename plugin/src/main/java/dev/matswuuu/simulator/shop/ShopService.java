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
import dev.matswuuu.simulator.player.hud.HudService;
import dev.matswuuu.simulator.requirement.listener.RequirementListener;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.guide.GuideRequirementContext;
import dev.matswuuu.simulator.shop.config.ShopCategoryDefinition;
import dev.matswuuu.simulator.shop.config.ShopConfig;
import dev.matswuuu.simulator.shop.config.ShopDefinition;
import dev.matswuuu.simulator.shop.config.ShopProductDefinition;
import dev.matswuuu.simulator.shop.handler.ShopHandler;

import java.util.*;
import java.util.concurrent.CompletableFuture;

public class ShopService {

    private final Set<ShopHandler<?>> shopHandlers = new HashSet<>();
    private final Map<String, Shop> shops = new HashMap<>();
    private final GameObjectService gameObjectService;
    private final SimulatorPlayerService<?> playerService;
    private final RequirementService requirementService;
    private final HudService hudService;

    public ShopService(GameObjectService gameObjectService,
                       SimulatorPlayerService<?> playerService,
                       ConfigSupplier<ShopConfig> shopConfig,
                       RequirementService requirementService,
                       HudService hudService) {
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
        this.requirementService = requirementService;
        this.hudService = hudService;
        shopConfig.onReload(_ -> shops.clear(), this::init);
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
                    List<GameObject> price = productDefinition.getPrice().entrySet().stream()
                            .map(e -> createCountable(e.getKey(), new BigNumber(e.getValue())))
                            .toList();
                    shopProduct.setPrice(price);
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

        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        List<Map.Entry<GameObject, BigNumber>> payment = new ArrayList<>();
        for (GameObject price : product.getPrice()) {
            BigNumber required = getQuantity(price).multiply(amount);
            GameObject owned = findCountable(inventory, price).orElse(null);
            if (owned == null || getQuantity(owned).lessThan(required)) {
                return CompletableFuture.completedFuture(SimulatorI18n.of(SimulatorI18n.COMMON_INSUFFICIENT_RESOURCES));
            }
            payment.add(Map.entry(owned, required));
        }

        if (!shopHandler.proceedPurchase(simulatorPlayer, product, amount)) {
            return CompletableFuture.completedFuture(SimulatorI18n.of(SimulatorI18n.SHOP_PURCHASE_FAILED));
        }

        simulatorPlayer.getShopStore().addBought(productId, totalQuantity);
        for (Map.Entry<GameObject, BigNumber> entry : payment) {
            ((SimulatorPlayerService) playerService).takeItem(simulatorPlayer, entry.getKey(), entry.getValue());
        }

        requirementService.callListeners(
                simulatorPlayer,
                BuyShopProductRequirement.class,
                new RequirementListener.Context(Map.of(
                        BuyShopProductRequirement.SHOP_NAME, shop.getId(),
                        BuyShopProductRequirement.PRODUCT_ID, gameObject.getName(),
                        BuyShopProductRequirement.QUANTITY, totalQuantity)
                )
        );

        hudService.showItemPickup(simulatorPlayer, "shop:" + productId, gameObject, totalQuantity);
        NotificationService.success(simulatorPlayer,
                SimulatorI18n.SHOP_PURCHASE_SUCCESS, gameObject.getDisplayName());
        return CompletableFuture.completedFuture("");
    }

    public BigNumber getMaxQuantity(SimulatorPlayer simulatorPlayer,
                                    Collection<? extends GameObject> balance,
                                    ShopProduct product,
                                    BigNumber boughtQuantity) {
        BigNumber max = null;

        for (GameObject price : product.getPrice()) {
            GameObject owned = findCountable(balance, price).orElse(null);
            if (owned == null) return BigNumber.ZERO;

            BigNumber affordable = getQuantity(owned)
                    .divide(getQuantity(price))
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
     * @return the countable items listed in the shop's payment resources, at the quantity the player
     * holds (zero if none)
     */
    public List<GameObject> getBalance(SimulatorPlayer simulatorPlayer, Shop shop) {
        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        List<GameObject> balance = new ArrayList<>();
        for (String paymentName : shop.getPaymentResources()) {
            Optional<GameObject> owned = inventory.getItem(paymentName)
                    .filter(item -> item instanceof CountableItem);
            if (owned.isPresent()) {
                balance.add(owned.get());
            } else if (gameObjectService.hasDefinition(paymentName)) {
                balance.add(createCountable(paymentName, BigNumber.ZERO));
            }
        }
        return balance;
    }

    private GameObject createCountable(String name, BigNumber quantity) {
        GameObject gameObject = gameObjectService.create(name);
        if (!(gameObject instanceof CountableItem countableItem)) {
            throw new IllegalStateException("Shop currency %s is not a countable item".formatted(name));
        }

        countableItem.setQuantity(quantity);
        return gameObject;
    }

    private Optional<GameObject> findCountable(SimulatorPlayerInventory inventory, GameObject target) {
        return findCountable(inventory.getItems(GameObject.class), target);
    }

    private Optional<GameObject> findCountable(Collection<? extends GameObject> items, GameObject target) {
        return items.stream()
                .filter(item -> item instanceof CountableItem)
                .filter(item -> Objects.equals(item.getStackKey(), target.getStackKey()))
                .findFirst()
                .map(item -> (GameObject) item);
    }

    private BigNumber getQuantity(GameObject gameObject) {
        BigNumber quantity = ((CountableItem) gameObject).getQuantity();
        return quantity == null ? BigNumber.ZERO : quantity;
    }

}
