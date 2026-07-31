package dev.matswuuu.simulator.rebirth.requirement;

import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.game.resource.config.GameResourceDefinition;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.config.requirement.ResourceRebirthRequirement;
import gg.cristalix.wada.Wada;

public class ResourceRequirementHandler implements RebirthRequirementHandler<ResourceRebirthRequirement, SimulatorPlayer> {

    private final GameObjectService gameObjectService;

    public ResourceRequirementHandler(GameObjectService gameObjectService) {
        this.gameObjectService = gameObjectService;
    }

    @Override
    public String getDisplayText(ResourceRebirthRequirement requirement,
                                 SimulatorPlayer simulatorPlayer) {
        GameResourceDefinition definition = gameObjectService.requireDefinition(requirement.getResourceName());
        return definition.getDisplayName();
    }

    @Override
    public String getDetails(ResourceRebirthRequirement requirement, SimulatorPlayer simulatorPlayer) {
        GameResourceDefinition definition = gameObjectService.requireDefinition(requirement.getResourceName());
        GameResource playerResource = simulatorPlayer.requireResource(requirement.getResourceName());
        return "%s %s из %s".formatted(definition.getTextDisplay().getText(),
                playerResource.getValue().getFormatted(), requirement.getValue().getFormatted());
    }

    @Override
    public double getProgress(ResourceRebirthRequirement requirement,
                              SimulatorPlayer simulatorPlayer) {
        GameResource resource = simulatorPlayer.requireResource(requirement.getResourceName());
        return resource.getValue().copy().divide(requirement.getValue()).toDouble();
    }

    @Override
    public void onReborn(ResourceRebirthRequirement requirement, SimulatorPlayer simulatorPlayer) {
        simulatorPlayer.subtractResource(requirement.getResourceName(), requirement.getValue());
    }

}
