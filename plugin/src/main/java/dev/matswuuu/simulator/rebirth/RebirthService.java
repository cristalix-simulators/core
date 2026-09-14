package dev.matswuuu.simulator.rebirth;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.config.RebirthConfig;
import dev.matswuuu.simulator.rebirth.config.RebirthLevelProperties;
import dev.matswuuu.simulator.requriement.RequirementService;
import dev.matswuuu.simulator.requriement.context.RebirthRequirementContext;
import dev.matswuuu.simulator.reward.RewardService;
import lombok.Getter;
import lombok.Setter;

import java.util.Optional;

public class RebirthService {

    @Getter
    private final RequirementService requirementService;
    @Getter
    private final RewardService rewardService;

    private final ConfigSupplier<RebirthConfig> rebirthConfig;
    @Setter
    private RebornHandler rebornHandler;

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

    public void reborn(SimulatorPlayer simulatorPlayer) {
        int nextRebirth = simulatorPlayer.getRebirth() + 1;
        RebirthLevelProperties rebirthLevel = getRebirthLevel(nextRebirth)
                .orElseThrow(() -> new IllegalStateException("No rebirth level for %s".formatted(nextRebirth)));

        if (requirementService.areRequirementsCompleted(rebirthLevel, new RebirthRequirementContext(simulatorPlayer, rebirthLevel))) {
            return;
        }

        rewardService.reward(rebirthLevel, simulatorPlayer);

        simulatorPlayer.setRebirth(nextRebirth);
        rebornHandler.onReborn(simulatorPlayer, rebirthLevel);
    }

    /**
     * Re-applies persistent (non-one-time) rewards from all achieved rebirth levels.
     * Called every time a player joins.
     */
    public void restoreRewards(SimulatorPlayer simulatorPlayer) {
        for (int rebirth = 1; rebirth <= simulatorPlayer.getRebirth(); rebirth++) {
            getRebirthLevel(rebirth).ifPresent(level ->
                    rewardService.applyPersistent(level, simulatorPlayer));
        }
    }

}
