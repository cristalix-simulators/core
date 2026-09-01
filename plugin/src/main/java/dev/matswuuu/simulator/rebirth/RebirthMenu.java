package dev.matswuuu.simulator.rebirth;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.Description;
import dev.matswuuu.simulator.requriement.RequirementHandlerRegistry;
import dev.matswuuu.simulator.requriement.config.Requirement;
import dev.matswuuu.simulator.upgrade.UpgradeHandlerRegistry;
import dev.matswuuu.simulator.upgrade.config.Upgrade;

public class RebirthMenu {

    private final RebirthService rebirthService;
    private final MessageService messageService;

    public RebirthMenu(RebirthService rebirthService, MessageService messageService) {
        this.rebirthService = rebirthService;
        this.messageService = messageService;
    }

    private OpenRebirthMenuPayload.Requirement to(RebirthRequirementContext context,
                                                  Requirement requirement) {
        RequirementHandlerRegistry requirementHandlerRegistry = rebirthService.getRequirementHandlerRegistry();
        Description description = requirementHandlerRegistry.getDescription(context, requirement);

        var r = new OpenRebirthMenuPayload.Requirement();
        r.setDisplayName(description.getDisplayName());
        r.setDetails(description.getInfo());
        r.setProgress(requirementHandlerRegistry.getRequirementProgress(context, requirement));
        return r;
    }

    private OpenRebirthMenuPayload.Upgrade to(RebirthUpgradeContext context,
                                              Upgrade upgrade) {
        SimulatorPlayer simulatorPlayer = context.getSimulatorPlayer();
        Upgrade previousUpgrade = rebirthService.getRebirthLevel(simulatorPlayer.getRebirth())
                .flatMap(rebirthLevelProperties -> rebirthLevelProperties.getUpgrades().stream()
                        .filter(v -> v.isAncestorTo(upgrade))
                        .findFirst()
                )
                .orElse(null);

        UpgradeHandlerRegistry upgradeHandlerRegistry = rebirthService.getUpgradeHandlerRegistry();
        Description description = upgradeHandlerRegistry.getDescription(context, previousUpgrade, upgrade);

        var u = new OpenRebirthMenuPayload.Upgrade();
        u.setDisplayName(description.getDisplayName());
        u.setDisplayValue(description.getInfo());
        return u;
    }

    public void open(SimulatorPlayer simulatorPlayer) {
        int currentRebirth = simulatorPlayer.getRebirth();
        int nextRebirth = currentRebirth + 1;

        var payload = new OpenRebirthMenuPayload();
        rebirthService.getRebirthLevel(nextRebirth).ifPresentOrElse(
                rebirthLevel -> {
                    var requirementContext = new RebirthRequirementContext(simulatorPlayer);
                    var upgradeContext = new RebirthUpgradeContext(simulatorPlayer);

                    payload.setCurrentRebirth(currentRebirth);
                    payload.setApproximateRebirthLeftMillis(rebirthService.getApproximateRebirthTime(simulatorPlayer));
                    payload.setMainRequirement(to(requirementContext, rebirthLevel.getMainRequirement()));
                    payload.setRequirements(rebirthLevel.getSubrequirements().stream()
                            .map(requirement -> to(requirementContext, requirement))
                            .toList());
                    payload.setUpgrades(rebirthLevel.getUpgrades().stream()
                            .map(upgrade -> to(upgradeContext, upgrade))
                            .toList());
                },
                () -> {
                    payload.setCurrentRebirth(OpenRebirthMenuPayload.MAX_REBIRTH);
                }
        );

        messageService.send(simulatorPlayer.getPlayer(), "sim:rebirth-m-op", payload);
    }

}
