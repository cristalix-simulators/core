package dev.matswuuu.simulator.requriement.handler.player;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.statistics.StatisticsKey;
import dev.matswuuu.simulator.requriement.config.TeleportToWorldRequirement;
import dev.matswuuu.simulator.requriement.context.PlayerRequirementContext;
import dev.matswuuu.simulator.requriement.handler.RequirementHandler;
import dev.matswuuu.simulator.util.Description;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;

public class PlayerTeleportToWorldRequirementHandler
        implements RequirementHandler<PlayerRequirementContext, TeleportToWorldRequirement> {

    private final SimulatorWorldService worldService;

    public PlayerTeleportToWorldRequirementHandler(SimulatorWorldService worldService) {
        this.worldService = worldService;
    }

    @Override
    public BigNumber getRequired(TeleportToWorldRequirement requirement) {
        return new BigNumber(1);
    }

    @Override
    public BigNumber getCompleted(PlayerRequirementContext context,
                                  TeleportToWorldRequirement requirement) {
        SimulatorPlayer target = context.getPlayer();
        if (hasVisited(target, requirement.getWorldName())) {
            return new BigNumber(1);
        }
        return BigNumber.ZERO;
    }

    private boolean hasVisited(SimulatorPlayer target, String worldName) {
        SimulatorWorld currentWorld = target.getCurrentWorld();
        if (currentWorld != null && worldName.equals(currentWorld.getId())) {
            return true;
        }
//        return target.getStatistic(StatisticsKey.visitedWorld(worldName)).toDouble() > 0;
        return false;
    }

    @Override
    public Description getDescription(PlayerRequirementContext context,
                                      TeleportToWorldRequirement requirement) {
        String displayName = worldService.getWorld(requirement.getWorldName())
                .map(SimulatorWorld::getDisplayName)
                .orElse(requirement.getWorldName());
        return Description.builder()
                .displayName("Посетите мир «%s»".formatted(displayName))
                .info("Телепортируйтесь в мир %s".formatted(displayName))
                .build();
    }

}
