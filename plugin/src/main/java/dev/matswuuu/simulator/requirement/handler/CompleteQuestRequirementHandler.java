package dev.matswuuu.simulator.requirement.handler;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.quest.QuestRequirementContext;
import dev.matswuuu.simulator.quest.QuestService;
import dev.matswuuu.simulator.quest.config.QuestBranchDefinition;
import dev.matswuuu.simulator.quest.config.QuestDefinition;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.config.CompleteQuestRequirement;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.util.Humanizer;
import org.apache.commons.lang3.StringUtils;

/**
 * Describes a {@link CompleteQuestRequirement} by the most specific target it names: a quest id
 * wins over a branch id, and a requirement naming neither counts any finished quest, matching
 * {@code CompleteQuestRequirementListener}.
 */
public class CompleteQuestRequirementHandler
        extends AbstractRequirementHandler<RequirementContext, CompleteQuestRequirement> {

    private final QuestService questService;

    public CompleteQuestRequirementHandler(QuestService questService) {
        this.questService = questService;
    }

    @Override
    public BigNumber getRequired(CompleteQuestRequirement requirement) {
        return new BigNumber(Math.max(1, requirement.getQuantity()));
    }

    @Override
    public BigNumber getCompleted(RequirementContext context, CompleteQuestRequirement requirement) {
        if (context instanceof QuestRequirementContext questContext && questContext.getQuest() == null) {
            return new BigNumber(Math.min(getRequired(requirement).toInt(),
                    questService.countCompletedQuests(questContext, requirement)));
        }
        return super.getCompleted(context, requirement);
    }

    @Override
    public RequirementDescription getDescription(RequirementContext context,
                                                 CompleteQuestRequirement requirement) {
        if (StringUtils.isNotBlank(requirement.getQuestId())) {
            QuestDefinition questDefinition = questService.requireQuestDefinition(requirement.getQuestId());
            return RequirementDescription.builder()
                    .displayName(SimulatorI18n.of(SimulatorI18n.REQUIREMENT_COMPLETE_QUEST, questDefinition.getDisplayName()))
                    .build();
        }

        String anyQuest = SimulatorI18n.of(Humanizer.plural(
                requirement.getQuantity(),
                SimulatorI18n.REQUIREMENT_ANY_QUEST_ONE,
                SimulatorI18n.REQUIREMENT_ANY_QUEST_FEW,
                SimulatorI18n.REQUIREMENT_ANY_QUEST_MANY
        ));

        if (StringUtils.isNotBlank(requirement.getBranchId())) {
            QuestBranchDefinition questBranchDefinition = questService.requireQuestBranchDefinition(requirement.getBranchId());
            return RequirementDescription.builder()
                    .displayName(SimulatorI18n.of(SimulatorI18n.REQUIREMENT_COMPLETE_QUEST_BRANCH,
                            anyQuest,
                            questBranchDefinition.getDisplayName()
                    ))
                    .build();
        }

        return RequirementDescription.builder()
                .displayName(SimulatorI18n.of(SimulatorI18n.REQUIREMENT_COMPLETE_QUEST_ANY, anyQuest))
                .build();
    }

}
