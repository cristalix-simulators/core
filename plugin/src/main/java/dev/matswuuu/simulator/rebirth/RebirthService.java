package dev.matswuuu.simulator.rebirth;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.config.RebirthConfig;
import dev.matswuuu.simulator.rebirth.config.RebirthLevelProperties;
import dev.matswuuu.simulator.requriement.RequirementService;
import dev.matswuuu.simulator.upgrade.UpgradeHandlerRegistry;
import lombok.Getter;
import lombok.Setter;

import java.util.Optional;

public class RebirthService {

    @Getter
    private final RequirementService requirementService;
    @Getter
    private final UpgradeHandlerRegistry upgradeHandlerRegistry = new UpgradeHandlerRegistry();

    private final ConfigSupplier<RebirthConfig> rebirthConfig;
    @Setter
    private RebornHandler rebornHandler;

    public RebirthService(ConfigSupplier<RebirthConfig> rebirthConfig,
                          RequirementService requirementService) {
        this.rebirthConfig = rebirthConfig;
        this.requirementService = requirementService;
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

        if (requirementService.areRequirementsCompleted(rebirthLevel, simulatorPlayer)) {
            return;
        }

        var upgradeContext = new RebirthUpgradeContext(simulatorPlayer);
        upgradeHandlerRegistry.upgrade(rebirthLevel, upgradeContext);

        simulatorPlayer.setRebirth(nextRebirth);
        rebornHandler.onReborn(simulatorPlayer, rebirthLevel);
    }

}
