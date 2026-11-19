package dev.matswuuu.simulator.requirement.handler;

import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.game.resource.config.GameResourceDefinition;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.QuestRequirementContext;
import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.requirement.RequirementDescription;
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
        if (context instanceof QuestRequirementContext questContext && questContext.getQuest() != null) {
            return questContext.getQuest().getRequirementsProgress()
                    .getOrDefault(requirement.getId(), BigNumber.ZERO);
        }

        SimulatorPlayer target = context.getSimulatorPlayer();
        return target.getResource(requirement.getResourceName())
                .map(GameResource::getValue)
                .orElse(BigNumber.ZERO);
    }

    @Override
    public RequirementDescription getDescription(PlayerRequirementContext context,
                                                 ResourceRequirement requirement) {
        GameResourceDefinition definition = gameObjectService.requireDefinition(requirement.getResourceName());
        return RequirementDescription.builder()
                .displayName(SimulatorI18n.of(SimulatorI18n.REQUIREMENT_RESOURCE,
                        definition.getTextDisplay().getText(), definition.getDisplayName()))
                .build();
    }

}
