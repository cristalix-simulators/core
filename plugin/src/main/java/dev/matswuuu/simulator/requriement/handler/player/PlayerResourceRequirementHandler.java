package dev.matswuuu.simulator.requriement.handler.player;

import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.game.resource.config.GameResourceDefinition;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.Description;
import dev.matswuuu.simulator.requriement.PlayerRequirementContext;
import dev.matswuuu.simulator.requriement.config.ResourceRequirement;
import dev.matswuuu.simulator.requriement.handler.BigNumberRequirementHandler;

public class PlayerResourceRequirementHandler extends BigNumberRequirementHandler<
        PlayerRequirementContext<SimulatorPlayer>,
        ResourceRequirement> {

    private final GameObjectService gameObjectService;

    public PlayerResourceRequirementHandler(GameObjectService gameObjectService) {
        this.gameObjectService = gameObjectService;
    }

    @Override
    protected BigNumber getValue(PlayerRequirementContext<SimulatorPlayer> context,
                                 ResourceRequirement requirement) {
        SimulatorPlayer simulatorPlayer = context.getSimulatorPlayer();
        return simulatorPlayer.getResource(requirement.getResourceName())
                .map(GameResource::getValue)
                .orElse(BigNumber.ZERO);
    }

    @Override
    public Description getDescription(PlayerRequirementContext<SimulatorPlayer> context,
                                      ResourceRequirement requirement) {
        SimulatorPlayer simulatorPlayer = context.getSimulatorPlayer();
        GameResourceDefinition definition = gameObjectService.requireDefinition(requirement.getResourceName());
        GameResource playerResource = simulatorPlayer.requireResource(requirement.getResourceName());

        return Description.builder()
                .displayName(definition.getDisplayName())
                .info("%s %s из %s".formatted(definition.getTextDisplay().getText(),
                        playerResource.getValue().getFormatted(), requirement.getValue().getFormatted()))
                .build();
    }

}
