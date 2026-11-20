package dev.matswuuu.simulator.requirement.handler;

import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.config.UseItemRequirement;

public class UseItemRequirementHandler
        extends AbstractRequirementHandler<RequirementContext, UseItemRequirement> {

    private final GameObjectService gameObjectService;

    public UseItemRequirementHandler(GameObjectService gameObjectService) {
        this.gameObjectService = gameObjectService;
    }

    @Override
    public BigNumber getRequired(UseItemRequirement requirement) {
        return requirement.getQuantity();
    }

    @Override
    public RequirementDescription getDescription(RequirementContext context,
                                                 UseItemRequirement requirement) {
        String itemName = requirement.getItemName();
        if (itemName == null) {
            return RequirementDescription.builder()
                    .displayName(SimulatorI18n.of(SimulatorI18n.REQUIREMENT_USE_ITEM))
                    .build();
        }

        GameObjectDefinition<?> definition = gameObjectService.requireDefinition(itemName);
        return RequirementDescription.builder()
                .displayName(SimulatorI18n.of(SimulatorI18n.REQUIREMENT_USE_ITEM_SPECIFIC, definition.getDisplayName()))
                .build();
    }

}
