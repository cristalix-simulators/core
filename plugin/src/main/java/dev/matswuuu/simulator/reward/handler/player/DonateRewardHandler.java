package dev.matswuuu.simulator.reward.handler.player;

import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.reward.GivenReward;
import dev.matswuuu.simulator.reward.RewardDescription;
import dev.matswuuu.simulator.reward.config.DonateReward;
import dev.matswuuu.simulator.reward.handler.RewardHandler;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.Nullable;

/**
 * Gives a {@link DonateReward} through {@link DonateService#grant}, so the product ends up in
 * {@code purchasedDonate} and its donate processor runs exactly as for a real purchase.
 *
 * <p>The name, description and display are taken from the game object definition with the same
 * id as the product (usually a perk), when there is one.
 */
@Slf4j
public class DonateRewardHandler implements RewardHandler<SimulatorPlayer, DonateReward> {

    private final DonateService donateService;
    private final GameObjectService gameObjectService;

    public DonateRewardHandler(DonateService donateService,
                               GameObjectService gameObjectService) {
        this.donateService = donateService;
        this.gameObjectService = gameObjectService;
    }

    @Override
    public @Nullable GivenReward reward(SimulatorPlayer target, DonateReward reward) {
        if (!donateService.grant(target, reward.getProductId(), reward.getCount())) {
            return null;
        }
        return new GivenReward(reward, getQuantity(target, reward));
    }

    @Override
    public RewardDescription getDescription(SimulatorPlayer target,
                                            DonateReward previousReward,
                                            DonateReward nextReward) {
        if (gameObjectService.getDefinition(nextReward.getProductId()).isEmpty()) {
            return RewardDescription.builder()
                    .displayName(nextReward.getProductId())
                    .build();
        }

        GameObject gameObject = gameObjectService.create(nextReward.getProductId());
        return RewardDescription.builder()
                .displayName(gameObject.getDisplayName())
                .description(gameObject.getDescription())
                .lore(gameObject.getExtraDescription())
                .build();
    }

    @Override
    public BigNumber getQuantity(SimulatorPlayer target, DonateReward reward) {
        return new BigNumber(reward.getCount());
    }

    /**
     * Copies the display of the matching game object definition onto the reward. An explicitly
     * configured display wins.
     */
    @Override
    public void enrich(DonateReward reward) {
        if (reward.getDisplay() != null) return;

        gameObjectService.getDefinition(reward.getProductId()).ifPresentOrElse(
                definition -> {
                    Display display = definition.getDisplay();
                    if (display != null) {
                        reward.setDisplay(display.copy());
                    }
                },
                () -> log.warn("No game object definition found for donate reward. productId={}",
                        reward.getProductId())
        );
    }

}
