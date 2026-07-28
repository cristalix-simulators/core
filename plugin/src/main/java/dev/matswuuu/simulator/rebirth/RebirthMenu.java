package dev.matswuuu.simulator.rebirth;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.config.requirement.RebirthRequirement;
import dev.matswuuu.simulator.rebirth.config.upgrade.RebirthUpgrade;
import dev.matswuuu.simulator.rebirth.requirement.RebirthRequirementHandler;
import dev.matswuuu.simulator.rebirth.upgrade.RebirthUpgradeHandler;

public class RebirthMenu {

    private final RebirthService rebirthService;
    private final MessageService messageService;

    public RebirthMenu(RebirthService rebirthService, MessageService messageService) {
        this.rebirthService = rebirthService;
        this.messageService = messageService;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private OpenRebirthMenuPayload.Requirement to(SimulatorPlayer simulatorPlayer, RebirthRequirement requirement) {
        RebirthRequirementHandler requirementHandler = rebirthService.getRequirementHandler(requirement);
        var r = new OpenRebirthMenuPayload.Requirement();
        r.setDisplayName(requirementHandler.getDisplayText(requirement, simulatorPlayer));
        r.setDetails(requirementHandler.getDetails(requirement, simulatorPlayer));
        r.setProgress(requirementHandler.getProgress(requirement, simulatorPlayer));
        return r;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private OpenRebirthMenuPayload.Upgrade to(SimulatorPlayer simulatorPlayer, RebirthUpgrade upgrade) {
        RebirthUpgradeHandler upgradeHandler = rebirthService.getUpgradeHandler(upgrade);
        var u = new OpenRebirthMenuPayload.Upgrade();
        u.setDisplayName(upgradeHandler.getDisplayName(upgrade));

        RebirthUpgrade previousUpgrade = rebirthService.getRebirthLevel(simulatorPlayer.getRebirth())
                .flatMap(rebirthLevelProperties -> rebirthLevelProperties.getUpgrades().stream()
                .filter(v -> v.isAncestorTo(upgrade))
                .findFirst()).orElse(null);
        u.setDisplayValue(upgradeHandler.getDisplayValue(previousUpgrade, upgrade));

        return u;
    }

    public void open(SimulatorPlayer simulatorPlayer) {
        int currentRebirth = simulatorPlayer.getRebirth();
        int nextRebirth = currentRebirth + 1;

        var payload = new OpenRebirthMenuPayload();
        rebirthService.getRebirthLevel(nextRebirth).ifPresentOrElse(
                rebirthLevel -> {
                    payload.setCurrentRebirth(currentRebirth);
                    payload.setApproximateRebirthLeftMillis(rebirthService.getApproximateRebirthTime(simulatorPlayer));
                    payload.setMainRequirement(to(simulatorPlayer, rebirthLevel.getMainRequirement()));
                    payload.setRequirements(rebirthLevel.getRequirements().stream()
                            .map(requirement -> to(simulatorPlayer, requirement))
                            .toList());
                    payload.setUpgrades(rebirthLevel.getUpgrades().stream()
                            .map(upgrade -> to(simulatorPlayer, upgrade))
                            .toList());
                },
                () -> {
                    payload.setCurrentRebirth(OpenRebirthMenuPayload.MAX_REBIRTH);
                }
        );

        messageService.send(simulatorPlayer.getPlayer(), "sim:rebirth-m-op", payload);
    }

}
