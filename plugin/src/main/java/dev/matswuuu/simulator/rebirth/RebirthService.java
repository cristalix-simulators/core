package dev.matswuuu.simulator.rebirth;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.config.RebirthConfig;
import dev.matswuuu.simulator.rebirth.config.RebirthLevelProperties;
import dev.matswuuu.simulator.rebirth.config.requirement.RebirthRequirement;
import dev.matswuuu.simulator.rebirth.config.upgrade.RebirthUpgrade;
import dev.matswuuu.simulator.rebirth.requirement.RebirthRequirementHandler;
import dev.matswuuu.simulator.rebirth.upgrade.RebirthUpgradeHandler;
import lombok.Setter;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

public class RebirthService {

    private final Set<RebirthRequirementHandler<?, ?>> requirementHandlers = new HashSet<>();
    private final Set<RebirthUpgradeHandler<?, ?>> upgradeHandlers = new HashSet<>();
    private final ConfigSupplier<RebirthConfig> rebirthConfig;
    @Setter
    private RebornHandler rebornHandler;

    public RebirthService(ConfigSupplier<RebirthConfig> rebirthConfig) {
        this.rebirthConfig = rebirthConfig;
    }

    public void registerRequirementHandler(RebirthRequirementHandler<?, ?> handler) {
        requirementHandlers.add(handler);
    }

    public void registerUpgradeHandler(RebirthUpgradeHandler<?, ?> handler) {
        upgradeHandlers.add(handler);
    }

    public RebirthRequirementHandler<?, ?> getRequirementHandler(RebirthRequirement requirement) {
        return requirementHandlers.stream()
                .filter(handler -> handler.supports(requirement))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("RebirthRequirementHandler not found for %s".formatted(requirement.getClass())));
    }

    public RebirthUpgradeHandler<?, ?> getUpgradeHandler(RebirthUpgrade upgrade) {
        return upgradeHandlers.stream()
                .filter(handler -> handler.supports(upgrade))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("RebirthUpgradeHandler not found for %s".formatted(upgrade.getClass())));
    }

    public Optional<RebirthLevelProperties> getRebirthLevel(int rebirth) {
        return Optional.ofNullable(rebirthConfig.get().getLevels().get(rebirth));
    }

    public long getApproximateRebirthTime(SimulatorPlayer simulatorPlayer) {
        return -1;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void reborn(SimulatorPlayer simulatorPlayer) {
        int nextRebirth = simulatorPlayer.getRebirth() + 1;
        RebirthLevelProperties rebirthLevel = getRebirthLevel(nextRebirth)
                .orElseThrow(() -> new IllegalStateException("No rebirth level for %s".formatted(nextRebirth)));

        Stream.concat(Stream.of(rebirthLevel.getMainRequirement()), rebirthLevel.getRequirements().stream())
                .forEach(requirement -> {
                    RebirthRequirementHandler handler = getRequirementHandler(requirement);
                    if (handler.getProgress(requirement, simulatorPlayer) < 1) {
                        throw new IllegalStateException("Requirement %s is not completed".formatted(requirement));
                    }
                    handler.onReborn(requirement, simulatorPlayer);
                });

        simulatorPlayer.setRebirth(nextRebirth);
        rebornHandler.onReborn(simulatorPlayer, rebirthLevel);
    }

}
