package dev.matswuuu.simulator.guide.requirement.handler;

import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.guide.requirement.OpenLootBoxRequirement;
import dev.matswuuu.simulator.lootbox.LootBoxService;
import dev.matswuuu.simulator.lootbox.ServerLootBox;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.context.GuideRequirementContext;
import dev.matswuuu.simulator.requriement.handler.RequirementHandler;
import dev.matswuuu.simulator.util.Description;

public class OpenLootBoxRequirementHandler implements RequirementHandler<GuideRequirementContext, OpenLootBoxRequirement> {

    private final LootBoxService lootBoxService;

    public OpenLootBoxRequirementHandler(LootBoxService lootBoxService) {
        this.lootBoxService = lootBoxService;
    }

    @Override
    public BigNumber getRequired(OpenLootBoxRequirement requirement) {
        return requirement.getCount() != null ? requirement.getCount() : new BigNumber(1);
    }

    @Override
    public BigNumber getCompleted(GuideRequirementContext context,
                                  OpenLootBoxRequirement requirement) {
        SimulatorPlayer target = context.getSimulatorPlayer();
        GuideState guideState = target.getGuideState();
        return guideState.getProgress(requirement.getId());
    }

    @Override
    public Description getDescription(GuideRequirementContext context,
                                      OpenLootBoxRequirement requirement) {
        ServerLootBox lootBox = lootBoxService.getLootBox(requirement.getLootBoxId())
                .orElseThrow(() -> new IllegalStateException(
                        "No loot box found for id: %s".formatted(requirement.getLootBoxId())));
        String title = lootBox.getSettings().getTitle();
        return Description.builder()
                .displayName("Откройте кейс «%s»".formatted(title))
                .info("Откройте " + title)
                .build();
    }

}
