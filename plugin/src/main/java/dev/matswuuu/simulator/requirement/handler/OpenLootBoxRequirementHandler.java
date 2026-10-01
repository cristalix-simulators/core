package dev.matswuuu.simulator.requirement.handler;

import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.config.OpenLootBoxRequirement;
import dev.matswuuu.simulator.lootbox.LootBoxService;
import dev.matswuuu.simulator.lootbox.ServerLootBox;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;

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
    public RequirementDescription getDescription(RequirementContext context,
                                                 OpenLootBoxRequirement requirement) {
        ServerLootBox lootBox = lootBoxService.getLootBox(requirement.getLootBoxId())
                .orElseThrow(() -> new IllegalStateException(
                        "No loot box found for id: %s".formatted(requirement.getLootBoxId())));
        String title = lootBox.getSettings().getTitle();
        return RequirementDescription.builder()
                .displayName("Откройте кейс §a«%s»§r".formatted(title))
                .build();
    }

}
