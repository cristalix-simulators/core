package dev.matswuuu.simulator.requirement.listener;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.config.TalkWithNpcRequirement;

import java.util.Objects;

public class TalkWithNpcRequirementListener
        extends AbstractRequirementListener<RequirementContext> {

    @Override
    protected boolean supports(Requirement requirement, Context context) {
        String npcKey = context.getData(TalkWithNpcRequirement.NPC_KEY);
        return requirement instanceof TalkWithNpcRequirement talkWithNpcRequirement
                && Objects.equals(talkWithNpcRequirement.getNpcKey(), npcKey);
    }

    @Override
    protected BigNumber getCount(Context context) {
        return context.getData(TalkWithNpcRequirement.COUNT);
    }

}
