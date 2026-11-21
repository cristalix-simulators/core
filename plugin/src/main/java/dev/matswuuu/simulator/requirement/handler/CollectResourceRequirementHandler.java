package dev.matswuuu.simulator.requirement.handler;

import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.resource.config.GameResourceDefinition;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.config.CollectResourceRequirement;

public class CollectResourceRequirementHandler
        extends AbstractRequirementHandler<RequirementContext, CollectResourceRequirement> {

    private final GameObjectService gameObjects;

    public CollectResourceRequirementHandler(GameObjectService gameObjects) {
        this.gameObjects = gameObjects;
    }

    @Override
    public BigNumber getRequired(CollectResourceRequirement requirement) {
        return requirement.getValue();
    }

    @Override
    public BigNumber getCompleted(RequirementContext context, CollectResourceRequirement requirement) {
        return super.getCompleted(context, requirement).atMost(getRequired(requirement));
    }

    @Override
    public RequirementDescription getDescription(RequirementContext context, CollectResourceRequirement requirement) {
        GameResourceDefinition definition = gameObjects.requireDefinition(requirement.getResourceName());
        return RequirementDescription.builder()
                .displayName(SimulatorI18n.of(SimulatorI18n.REQUIREMENT_RESOURCE,
                        definition.getTextDisplay().getText(), definition.getDisplayName()))
                .build();
    }
}
