package dev.matswuuu.simulator.requirement.handler;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.config.BuyShopProductRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.shop.ShopService;
import dev.matswuuu.simulator.shop.Shop;
import dev.matswuuu.simulator.shop.ShopProduct;

public class BuyShopProductRequirementHandler
        extends AbstractRequirementHandler<RequirementContext, BuyShopProductRequirement> {

    private final ShopService shopService;

    public BuyShopProductRequirementHandler(ShopService shopService) {
        this.shopService = shopService;
    }

    @Override
    public BigNumber getRequired(BuyShopProductRequirement requirement) {
        return requirement.getQuantity();
    }

    @Override
    public RequirementDescription getDescription(RequirementContext context, BuyShopProductRequirement requirement) {
        Shop shop = shopService.getShop(requirement.getShopName())
                .orElseThrow(() -> new IllegalStateException(
                        "No shop found for id: %s".formatted(requirement.getShopName())));
        ShopProduct product = shop.getProduct(requirement.getProductId())
                .orElseThrow(() -> new IllegalStateException(
                        "No product found for id: %s in shop: %s"
                                .formatted(requirement.getProductId(), requirement.getShopName())));

        GameObject gameObject = product.getGameObject();
        return RequirementDescription.builder()
                .displayName("Купите %s«%s»§r".formatted(gameObject.getDisplayNameColor(), gameObject.getDisplayName()))
                .build();
    }

}
