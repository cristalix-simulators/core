package dev.matswuuu.simulator.guide.requirement.handler;

import dev.matswuuu.simulator.guide.requirement.OpenLootBoxRequirement;
import dev.matswuuu.simulator.lootbox.LootBoxService;
import dev.matswuuu.simulator.lootbox.ServerLootBox;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requriement.context.RequirementContext;
import dev.matswuuu.simulator.requriement.handler.AbstractRequirementHandler;
import dev.matswuuu.simulator.util.Description;

public class OpenLootBoxRequirementHandler
        extends AbstractRequirementHandler<RequirementContext, OpenLootBoxRequirement> {

    private final LootBoxService lootBoxService;

    public OpenLootBoxRequirementHandler(LootBoxService lootBoxService) {
        this.lootBoxService = lootBoxService;
    }

    @Override
    public BigNumber getRequired(OpenLootBoxRequirement requirement) {
        return requirement.getCount() != null ? requirement.getCount() : new BigNumber(1);
    }

    @Override
    public Description getDescription(RequirementContext context,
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
