package dev.matswuuu.simulator.reward.handler.player;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.perk.PerkService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.hud.HudService;
import dev.matswuuu.simulator.reward.GivenReward;
import dev.matswuuu.simulator.reward.RewardDescription;
import dev.matswuuu.simulator.reward.config.PerkReward;
import dev.matswuuu.simulator.reward.handler.RewardHandler;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.Nullable;

/**
 * Unlocks a {@link PerkReward} through {@link PerkService#grant}, so the perk is stored and rebuilt
 * exactly like a purchased one.
 *
 * <p>Gives nothing when the player already has the perk, which keeps a repeated grant silent.
 */
@Slf4j
public class PerkRewardHandler implements RewardHandler<SimulatorPlayer, PerkReward> {

    private final PerkService perkService;
    private final GameObjectService gameObjectService;
    private final HudService hudService;

    public PerkRewardHandler(PerkService perkService,
                             GameObjectService gameObjectService,
                             HudService hudService) {
        this.perkService = perkService;
        this.gameObjectService = gameObjectService;
        this.hudService = hudService;
    }

    @Override
    public @Nullable GivenReward reward(SimulatorPlayer target, PerkReward reward) {
        if (!perkService.grant(target, reward.getName())) {
            return null;
        }

        GameObject perk = gameObjectService.create(reward.getName(), target);
        hudService.showItemPickup(target, "reward:" + reward.getName(), perk, new BigNumber(1));
        return new GivenReward(reward, new BigNumber(1));
    }

    @Override
    public RewardDescription getDescription(SimulatorPlayer target,
                                            PerkReward previousReward,
                                            PerkReward nextReward) {
        GameObject perk = gameObjectService.create(nextReward.getName());
        return RewardDescription.builder()
                .displayName(perk.getDisplayName())
                .description(perk.getDescription())
                .lore(perk.getExtraDescription())
                .build();
    }

    /**
     * Copies the display of the perk definition onto the reward. An explicitly configured display
     * wins.
     */
    @Override
    public void enrich(PerkReward reward) {
        if (reward.getDisplay() != null) return;

        gameObjectService.getDefinition(reward.getName()).ifPresentOrElse(
                definition -> {
                    Display display = definition.getDisplay();
                    if (display != null) {
                        reward.setDisplay(display.copy());
                    }
                },
                () -> log.warn("No perk definition found for perk reward. name={}", reward.getName())
        );
    }

}
