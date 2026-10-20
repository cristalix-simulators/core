package dev.matswuuu.simulator.requirement.handler;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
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
        // The first entry is the box the requirement is written about; the rest are the same case in
        // another currency and would only repeat this title.
        String lootBoxId = requirement.getLootBoxIds().get(0);
        ServerLootBox lootBox = lootBoxService.getLootBox(lootBoxId)
                .orElseThrow(() -> new IllegalStateException(
                        "No loot box found for id: %s".formatted(lootBoxId)));
        String title = lootBox.getSettings().getTitle();
        return RequirementDescription.builder()
                .displayName(SimulatorI18n.of(SimulatorI18n.REQUIREMENT_OPEN_LOOT_BOX, title))
                .build();
    }

}
