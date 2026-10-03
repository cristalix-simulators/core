package dev.matswuuu.simulator.requirement.listener;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.config.world.TeleportToWorldRequirement;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementService;

/**
 * Credits {@link TeleportToWorldRequirement} progress when a player arrives in the pinned world.
 * The requirement asks for a single visit, so every arrival is worth exactly one.
 */
public class TeleportToWorldRequirementListener
        extends AbstractRequirementListener<RequirementContext> {

    public TeleportToWorldRequirementListener(RequirementService requirementService) {
        super(requirementService);
    }

    @Override
    protected boolean supports(Requirement requirement, Context context) {
        String worldName = context.getData(TeleportToWorldRequirement.WORLD_NAME);
        return requirement instanceof TeleportToWorldRequirement teleportRequirement
                && teleportRequirement.getWorldName().equals(worldName);
    }

    @Override
    protected BigNumber getCount(Context context) {
        return new BigNumber(1);
    }

}
