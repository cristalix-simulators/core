package dev.matswuuu.simulator.guide.requirement.listener;

import dev.matswuuu.simulator.guide.GuideService;
import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.guide.requirement.BuyShopProductRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.RequirementListener;
import dev.matswuuu.simulator.requriement.config.Requirement;
import dev.matswuuu.simulator.requriement.config.Requirement;
import jakarta.validation.Valid;

public class GuideShopRequirementListener implements RequirementListener<SimulatorPlayer> {

    private final GuideService guideService;

    public GuideShopRequirementListener(GuideService guideService) {
        this.guideService = guideService;
    }

    @Override
    public void onCompleted(SimulatorPlayer target, Class<? extends Requirement> targetRequirement, Context context) {
        if (targetRequirement != BuyShopProductRequirement.class) {
            return;
        }

        String shopName = context.getData(BuyShopProductRequirement.SHOP_NAME);
        String productId = context.getData(BuyShopProductRequirement.PRODUCT_ID);
        BigNumber quantity = context.getData(BuyShopProductRequirement.QUANTITY);
        if (shopName == null || productId == null || quantity == null) {
            return;
        }

        GuideState guideState = target.getGuideState();
        guideService.getStage(guideState.getCurrentStageId()).ifPresent(stage -> {
            for (Requirement requirement : stage.getRequirements()) {
                if (!(requirement instanceof BuyShopProductRequirement shopRequirement)) continue;
                if (!shopRequirement.getShopName().equals(shopName)) continue;
                if (!shopRequirement.getProductId().equals(productId)) continue;

                guideState.addProgress(shopRequirement.getId(), quantity);
            }
        });
    }

}
