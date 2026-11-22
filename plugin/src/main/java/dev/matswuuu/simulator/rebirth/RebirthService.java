package dev.matswuuu.simulator.rebirth;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.guide.GuideRequirementContext;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.config.RebirthConfig;
import dev.matswuuu.simulator.rebirth.config.RebirthLevelProperties;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.rebirth.RebornRequirement;
import dev.matswuuu.simulator.requirement.listener.RequirementListener;
import dev.matswuuu.simulator.reward.RewardService;
import dev.matswuuu.simulator.reward.config.Reward;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.Optional;

@Slf4j
public class RebirthService {

    private final RequirementService requirementService;
    @Getter
    private final RewardService rewardService;
    private final ConfigSupplier<RebirthConfig> rebirthConfig;
    @Setter
    private RebornHandler<?> rebornHandler;

    public RebirthService(ConfigSupplier<RebirthConfig> rebirthConfig,
                          RequirementService requirementService,
                          RewardService rewardService) {
        this.rebirthConfig = rebirthConfig;
        this.requirementService = requirementService;
        this.rewardService = rewardService;
    }

    public Optional<RebirthLevelProperties> getRebirthLevel(int rebirth) {
        return Optional.ofNullable(rebirthConfig.get().getLevels().get(rebirth));
    }

    public long getApproximateRebirthTime(SimulatorPlayer simulatorPlayer) {
        return -1;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public void reborn(SimulatorPlayer simulatorPlayer) {
        int nextRebirth = simulatorPlayer.getRebirth() + 1;
        RebirthLevelProperties rebirthLevel = getRebirthLevel(nextRebirth)
                .orElseThrow(() -> new IllegalStateException("No rebirth level for %s".formatted(nextRebirth)));

        RebirthRequirementContext context = new RebirthRequirementContext(simulatorPlayer, rebirthLevel);
        if (!requirementService.areRequirementsCompleted(rebirthLevel, context)) {
            log.warn("Rebirth requirements are not completed. playerId={}, rebirthLevel={}",
                    simulatorPlayer.getId(), nextRebirth);
            return;
        }

        simulatorPlayer.setRebirth(nextRebirth);
        requirementService.callListeners(
                simulatorPlayer,
                RebornRequirement.class,
                new RequirementListener.Context(Map.of())
        );
        ((RebornHandler) rebornHandler).onReborn(simulatorPlayer, rebirthLevel);
        // Stat rewards are absolute per level and come from RebirthLevelStatProvider, which
        // follows the stored rebirth. Granting them here would stack them on top of it.
        rewardService.reward(
                rebirthLevel.getRewards().stream().filter(Reward::isOneTime).toList(),
                simulatorPlayer
        );
        simulatorPlayer.invalidateStatCache();
    }

    /**
     * Registers the stat bonus of the player's current rebirth level. Called every time a player joins.
     */
    public void registerStatProvider(SimulatorPlayer simulatorPlayer) {
        simulatorPlayer.registerStatProvider(
                new RebirthLevelStatProvider(simulatorPlayer.getRebirthStore(), rebirthConfig));
    }

}
