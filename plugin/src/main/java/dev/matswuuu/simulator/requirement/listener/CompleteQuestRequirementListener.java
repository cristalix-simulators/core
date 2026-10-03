package dev.matswuuu.simulator.requirement.listener;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.config.CompleteQuestRequirement;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementService;
import org.apache.commons.lang3.StringUtils;

/**
 * Credits {@link CompleteQuestRequirement} progress on every finished quest.
 *
 * <p>The requirement names its target two ways and both are checked: {@code questId} pins one quest,
 * {@code branchId} pins the branch whose quests it counts. Either left blank accepts anything in that
 * dimension, so a requirement naming neither counts every quest and one naming both only counts the
 * quest it names while it sits in the branch it names. A pinned branch is compared against the
 * branch the finished quest belongs to rather than a lookup of the pinned quest, which is what keeps
 * a quest id that has been moved between branches from being counted twice over.
 *
 * <p>Each completed quest is worth the count the payload publishes rather than a hardcoded one, so
 * a publisher settling several quests in a single step credits them all. The requirement's own
 * {@code quantity} stays the target, as it is for every other requirement: it is read by
 * {@code CompleteQuestRequirementHandler#getRequired}, never spent as an increment.
 *
 * <p>A quest may sit in the branch it is told to complete, which lets a quest credit its own
 * completion. That terminates: the credit can only cross again if the requirement was still
 * outstanding, and the completion bracket in {@code AbstractRequirementListener#credit} reads the
 * requirement before writing, so an already complete one is credited without being announced.
 */
public class CompleteQuestRequirementListener
        extends AbstractRequirementListener<RequirementContext> {

    public CompleteQuestRequirementListener(RequirementService requirementService) {
        super(requirementService);
    }

    @Override
    protected boolean supports(Requirement requirement, Context context) {
        if (!(requirement instanceof CompleteQuestRequirement questRequirement)) {
            return false;
        }

        return matches(questRequirement.getQuestId(), context.getData(CompleteQuestRequirement.QUEST_ID))
                && matches(questRequirement.getBranchId(), context.getData(CompleteQuestRequirement.BRANCH_ID));
    }

    @Override
    protected BigNumber getCount(Context context) {
        return context.getData(CompleteQuestRequirement.QUANTITY);
    }

    /**
     * A blank pin accepts whatever the finished quest turned out to be; anything else has to equal
     * it. Both sides are compared as absent-or-equal rather than with {@code Objects#equals} alone,
     * because a config may name its target as an empty string and a quest whose branch the config no
     * longer knows resolves to no id at all — neither is a reason to credit a requirement that named
     * something specific.
     */
    private boolean matches(String pinned, String finished) {
        return StringUtils.isBlank(pinned) || StringUtils.equals(pinned, finished);
    }

}
