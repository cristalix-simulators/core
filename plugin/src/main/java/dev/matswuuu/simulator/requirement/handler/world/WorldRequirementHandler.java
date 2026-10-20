package dev.matswuuu.simulator.requirement.handler.world;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.config.world.WorldRequirement;
import dev.matswuuu.simulator.requirement.handler.RequirementHandler;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;

/**
 * Reads the answer out of the world itself rather than out of recorded progress, so the context is
 * declared here instead of delegated: there is nothing to record a visit against, and the worlds
 * a player has open only ever grow, which is what makes this safe to gate a whole branch on.
 *
 * <p>Implemented against {@link RequirementHandler} rather than
 * {@code AbstractRequirementHandler}, whose delegate requirement is the progress-backed mechanism
 * this has no use for. The inherited {@code supports} still resolves the pair, because it reads
 * the direct generic interface.
 */
public class WorldRequirementHandler implements RequirementHandler<PlayerRequirementContext, WorldRequirement> {

    private final SimulatorWorldService worldService;

    public WorldRequirementHandler(SimulatorWorldService worldService) {
        this.worldService = worldService;
    }

    @Override
    public BigNumber getRequired(WorldRequirement requirement) {
        return new BigNumber(1);
    }

    @Override
    public BigNumber getCompleted(PlayerRequirementContext context, WorldRequirement requirement) {
        SimulatorPlayer simulatorPlayer = context.getSimulatorPlayer();
        // requireWorld, not getWorld: an id that resolves to nothing is a typo in the config, and a
        // quiet false here would read as a world the player has simply not opened yet. Where this
        // sits behind a wider catch, that catch turns the throw into a locked branch and a log line.
        SimulatorWorld world = worldService.requireWorld(requirement.getWorldId());
        return worldService.isAvailable(simulatorPlayer, world) ? new BigNumber(1) : BigNumber.ZERO;
    }

    @Override
    public RequirementDescription getDescription(PlayerRequirementContext context, WorldRequirement requirement) {
        String displayName = worldService.requireWorld(requirement.getWorldId()).getDisplayName();
        return RequirementDescription.builder()
                .displayName(SimulatorI18n.of(SimulatorI18n.REQUIREMENT_WORLD, displayName))
                .build();
    }

}
