package dev.matswuuu.simulator.shop;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.menu.MenuService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.shop.payload.BuyShopProductPayload;
import dev.matswuuu.simulator.shop.payload.OpenShopMenuPayload;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
public class ShopMenu {

    private final ShopService shopService;
    private final MenuService menuService;
    private final MessageService messageService;

    public ShopMenu(ShopService shopService,
                    MenuService menuService,
                    MessageService messageService) {
        this.shopService = shopService;
        this.menuService = menuService;
        this.messageService = messageService;

        messageService.registerListener(
                BuyShopProductPayload.CHANNEL, BuyShopProductPayload.class,
                this::buy
        );
    }

    public void open(SimulatorPlayer simulatorPlayer, String shopId) {
        Shop shop = shopService.getShop(shopId)
                .orElseThrow(() -> new IllegalStateException("Shop not found"));
        open(simulatorPlayer, shop);
    }

    public void open(SimulatorPlayer simulatorPlayer, Shop shop) {
        Set<GameResource> resources = simulatorPlayer.getInventory().getItems(GameResource.class).stream()
                .filter(resource -> shop.getPaymentResources().contains(resource.getName()))
                .collect(Collectors.toSet());

        PlayerShopStore shopStore = simulatorPlayer.getShopStore();
        Map<String, BigNumber> maxQuantities = new HashMap<>();
        for (ShopCategory category : shop.getCategories()) {
            for (ShopProduct product : category.getProducts()) {
                String productId = PlayerShopStore.key(shop.getId(), product.getGameObject().getName());
                maxQuantities.put(productId,
                        shopService.getMaxQuantity(simulatorPlayer, resources, product, shopStore.getBought(productId)));
            }
        }

        var payload = new OpenShopMenuPayload(
                shop,
                resources,
                Map.copyOf(shopStore.getBoughtProducts()),
                maxQuantities
        );
        messageService.send(simulatorPlayer.getPlayer(), OpenShopMenuPayload.CHANNEL, payload);
    }

    private void buy(Player player, BuyShopProductPayload payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        Shop shop = shopService.getShop(payload.getShopId())
                .orElseThrow(() -> new IllegalStateException("Shop not found"));
        ShopProduct product = shop.getProduct(payload.getProductName())
                .orElseThrow(() -> new IllegalStateException("Product not found"));

        shopService.buy(simulatorPlayer, shop, product, payload.getAmount())
                .whenComplete((errorMessage, throwable) -> {
                    if (throwable != null) {
                        log.error("Failed to proceed shop purchase. payload={}", payload, throwable);
                        errorMessage = SimulatorI18n.of(SimulatorI18n.SHOP_ERROR);
                    }
                    open(simulatorPlayer, shop); // Update menu
                    menuService.showError(simulatorPlayer, errorMessage);
                });
    }

}
