package dev.matswuuu.simulator.requirement.handler;

import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.game.resource.config.GameResourceDefinition;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.util.Description;
import dev.matswuuu.simulator.requirement.config.ResourceRequirement;

public class ResourceRequirementHandler
        extends BigNumberRequirementHandler<PlayerRequirementContext, ResourceRequirement> {

    private final GameObjectService gameObjectService;

    public ResourceRequirementHandler(GameObjectService gameObjectService) {
        this.gameObjectService = gameObjectService;
    }

    @Override
    public BigNumber getCompleted(PlayerRequirementContext context,
                                  ResourceRequirement requirement) {
        SimulatorPlayer target = context.getSimulatorPlayer();
        return target.getResource(requirement.getResourceName())
                .map(GameResource::getValue)
                .orElse(BigNumber.ZERO);
    }

    @Override
    public Description getDescription(PlayerRequirementContext context,
                                      ResourceRequirement requirement) {
        SimulatorPlayer target = context.getSimulatorPlayer();
        GameResourceDefinition definition = gameObjectService.requireDefinition(requirement.getResourceName());
        GameResource playerResource = target.requireResource(requirement.getResourceName());

        return Description.builder()
                .displayName(definition.getDisplayName())
                .info("%s %s из %s".formatted(definition.getTextDisplay().getText(),
                        playerResource.getValue().getFormatted(), requirement.getValue().getFormatted()))
                .build();
    }

}
