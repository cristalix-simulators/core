package dev.matswuuu.simulator.rebirth;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.config.RebirthConfig;
import dev.matswuuu.simulator.rebirth.config.RebirthLevelProperties;
import dev.matswuuu.simulator.requriement.RequirementHandlerRegistry;
import dev.matswuuu.simulator.upgrade.UpgradeHandlerRegistry;
import lombok.Getter;
import lombok.Setter;

import java.util.Optional;
import java.util.stream.Stream;

public class RebirthService {

    @Getter
    private final RequirementHandlerRegistry requirementHandlerRegistry = new RequirementHandlerRegistry();
    @Getter
    private final UpgradeHandlerRegistry upgradeHandlerRegistry = new UpgradeHandlerRegistry();

    private final ConfigSupplier<RebirthConfig> rebirthConfig;
    @Setter
    private RebornHandler rebornHandler;

    public RebirthService(ConfigSupplier<RebirthConfig> rebirthConfig) {
        this.rebirthConfig = rebirthConfig;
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

        var requirementContext = new RebirthRequirementContext(simulatorPlayer);
        if (requirementHandlerRegistry.areRequirementsCompleted(rebirthLevel, requirementContext)) {
            return;
        }

        var upgradeContext = new RebirthUpgradeContext(simulatorPlayer);
        upgradeHandlerRegistry.upgrade(rebirthLevel, upgradeContext);

        simulatorPlayer.setRebirth(nextRebirth);
        rebornHandler.onReborn(simulatorPlayer, rebirthLevel);
    }

}
