package dev.matswuuu.simulator.guide.requirement.handler;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.guide.requirement.BuyShopProductRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.requriement.context.GuideRequirementContext;
import dev.matswuuu.simulator.requriement.handler.RequirementHandler;
import dev.matswuuu.simulator.shop.ShopService;
import dev.matswuuu.simulator.shop.Shop;
import dev.matswuuu.simulator.shop.ShopProduct;
import dev.matswuuu.simulator.util.Description;

public class BuyShopProductRequirementHandler implements RequirementHandler<GuideRequirementContext, BuyShopProductRequirement> {

    private final ShopService shopService;

    public BuyShopProductRequirementHandler(ShopService shopService) {
        this.shopService = shopService;
    }

    @Override
    public BigNumber getRequired(BuyShopProductRequirement requirement) {
        return requirement.getQuantity() != null ? requirement.getQuantity() : new BigNumber(1);
    }

    @Override
    public BigNumber getCompleted(GuideRequirementContext context,
                                  BuyShopProductRequirement requirement) {
        SimulatorPlayer target = context.getPlayer();
        GuideState guideState = target.getGuideState();
        return guideState.getProgress(requirement.getId());
    }

    @Override
    public Description getDescription(GuideRequirementContext context,
                                      BuyShopProductRequirement requirement) {
        Shop shop = shopService.getShop(requirement.getShopName())
                .orElseThrow(() -> new IllegalStateException(
                        "No shop found for id: %s".formatted(requirement.getShopName())));
        ShopProduct product = shop.getProduct(requirement.getProductId())
                .orElseThrow(() -> new IllegalStateException(
                        "No product found for id: %s in shop: %s"
                                .formatted(requirement.getProductId(), requirement.getShopName())));

        GameObject gameObject = product.getGameObject();
        return Description.builder()
                .displayName("Купите %s«%s»".formatted(gameObject.getDisplayNameColor(), gameObject.getDisplayName()))
                .info("Купите " + gameObject.getDisplayName())
                .build();
    }

}
