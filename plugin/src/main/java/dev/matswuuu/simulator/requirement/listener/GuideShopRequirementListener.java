package dev.matswuuu.simulator.requirement.listener;

import dev.matswuuu.simulator.requirement.config.BuyShopProductRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementService;

public class GuideShopRequirementListener extends AbstractRequirementListener<RequirementContext> {

    public GuideShopRequirementListener(RequirementService requirementService) {
        super(requirementService);
    }

    @Override
    protected boolean supports(Requirement requirement, Context context) {
        String shopName = context.getData(BuyShopProductRequirement.SHOP_NAME);
        String productId = context.getData(BuyShopProductRequirement.PRODUCT_ID);
        return requirement instanceof BuyShopProductRequirement shopRequirement
                && shopRequirement.getShopName().equals(shopName)
                && shopRequirement.getProductId().equals(productId);
    }

    @Override
    protected BigNumber getCount(Context context) {
        return context.getData(BuyShopProductRequirement.QUANTITY);
    }

}
