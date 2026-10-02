package dev.matswuuu.simulator.requirement.handler;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.quest.QuestService;
import dev.matswuuu.simulator.quest.config.QuestBranchDefinition;
import dev.matswuuu.simulator.quest.config.QuestDefinition;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.config.CompleteQuestRequirement;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.util.Humanizer;
import org.apache.commons.lang3.StringUtils;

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
    public RequirementDescription getDescription(RequirementContext context,
                                      CompleteQuestRequirement requirement) {
        if (StringUtils.isNotBlank(requirement.getQuestId())) {
            QuestDefinition questDefinition = questService.requireQuestDefinition(requirement.getQuestId());
            return RequirementDescription.builder()
                    .displayName("Выполните задание §a«%s»§r".formatted(questDefinition.getDisplayName()))
                    .build();
        } else if (StringUtils.isNotBlank(requirement.getBranchId())) {
            QuestBranchDefinition questBranchDefinition = questService.requireQuestBranchDefinition(requirement.getBranchId());
            int required = requirement.getQuantity();

            return RequirementDescription.builder()
                    .displayName("Выполните %s ветки §a«%s»§r".formatted(
                            Humanizer.plural(required, "любое задание", "любые задания", "любых заданий"),
                            questBranchDefinition.getDisplayName()
                    ))
                    .build();
        }

        throw new IllegalStateException();
    }

}
