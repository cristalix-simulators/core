package dev.matswuuu.simulator.guide.requirement.handler;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.guide.requirement.BuyShopProductRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.config.Requirement;
import dev.matswuuu.simulator.requriement.context.GuideRequirementContext;
import dev.matswuuu.simulator.requriement.context.RequirementContext;
import dev.matswuuu.simulator.requriement.handler.AbstractRequirementHandler;
import dev.matswuuu.simulator.requriement.handler.RequirementHandler;
import dev.matswuuu.simulator.shop.ShopService;
import dev.matswuuu.simulator.shop.Shop;
import dev.matswuuu.simulator.shop.ShopProduct;
import dev.matswuuu.simulator.util.Description;

public class BuyShopProductRequirementHandler<C extends RequirementContext>
        extends AbstractRequirementHandler<C, BuyShopProductRequirement> {

    private final ShopService shopService;

    public BuyShopProductRequirementHandler(ShopService shopService) {
        this.shopService = shopService;
    }

    @Override
    public boolean supports(RequirementContext context, Requirement requirement) {
        return context instanceof GuideRequirementContext && requirement instanceof BuyShopProductRequirement;
    }

    @Override
    public BigNumber getRequired(BuyShopProductRequirement requirement) {
        return requirement.getQuantity() != null ? requirement.getQuantity() : new BigNumber(1);
    }

    @Override
    public BigNumber getCompleted(C context, BuyShopProductRequirement requirement) {
        GuideRequirementContext guideContext = (GuideRequirementContext) context;
        return guideContext.getSimulatorPlayer().getGuideState().getProgress(requirement.getId());
    }

    @Override
    public Description getDescription(C context, BuyShopProductRequirement requirement) {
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
