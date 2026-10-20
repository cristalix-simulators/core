package dev.matswuuu.simulator.requirement.handler;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.player.SimulatorPlayer;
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

    /**
     * Floors credited progress at what the product's remaining purchase allowance can still reach.
     *
     * <p>Credited progress is whatever the per-context listener recorded, and it only ever grows on a
     * successful purchase, so it can lag behind what the player has already bought. {@link ShopService#buy}
     * caps the lifetime total at {@link ShopProduct#getLimit()} ({@link ShopProduct#isLimitExceeded}), so
     * bought plus everything still purchasable can never exceed that limit. Progress is therefore floored
     * at {@code required - remaining}, where {@code remaining = limit - bought}: the point from which
     * spending the whole remaining allowance finishes the requirement. Limit 10, required 5, bought 8,
     * credited 0 reports 3, leaving the last 2 allowed purchases to complete it.
     *
     * <p>When the allowance is already spent there is nothing left to reach for, so the requirement reports
     * {@code required} rather than stalling below it - limit 3, required 5, bought 3 would otherwise stay at
     * 3/5 forever and block the quest or guide stage holding it. Without a limit ({@code limit <= 0}) there is
     * no ceiling on purchases and credited progress stands on its own.
     */
    @Override
    public BigNumber getCompleted(RequirementContext context, BuyShopProductRequirement requirement) {
        BigNumber completed = super.getCompleted(context, requirement);
        BigNumber required = getRequired(requirement);
        if (completed.greaterThanOrEqual(required)) {
            return completed;
        }

        ShopProduct product = findProduct(requirement);
        BigNumber limit = product.getLimit();
        if (limit == null || !limit.greaterThan(BigNumber.ZERO)) {
            return completed;
        }

        SimulatorPlayer player = context.getSimulatorPlayer();
        BigNumber bought = player.getShopStore().getBought(requirement.getShopName(), requirement.getProductId());
        BigNumber remaining = limit.subtract(bought);
        if (!remaining.greaterThan(BigNumber.ZERO)) {
            return required;
        }

        BigNumber reachable = required.subtract(remaining);
        return completed.greaterThan(reachable) ? completed : reachable;
    }

    @Override
    public RequirementDescription getDescription(RequirementContext context, BuyShopProductRequirement requirement) {
        GameObject gameObject = findProduct(requirement).getGameObject();
        return RequirementDescription.builder()
                .displayName(SimulatorI18n.of(SimulatorI18n.REQUIREMENT_BUY_SHOP_PRODUCT, gameObject.getDisplayNameColor(), gameObject.getDisplayName()))
                .build();
    }

    private ShopProduct findProduct(BuyShopProductRequirement requirement) {
        Shop shop = shopService.getShop(requirement.getShopName())
                .orElseThrow(() -> new IllegalStateException(
                        "No shop found for id: %s".formatted(requirement.getShopName())));
        return shop.getProduct(requirement.getProductId())
                .orElseThrow(() -> new IllegalStateException(
                        "No product found for id: %s in shop: %s"
                                .formatted(requirement.getProductId(), requirement.getShopName())));
    }

}
