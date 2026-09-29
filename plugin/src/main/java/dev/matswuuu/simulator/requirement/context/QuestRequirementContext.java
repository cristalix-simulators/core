package dev.matswuuu.simulator.requirement.context;

import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.PlayerQuestStore;
import dev.matswuuu.simulator.quest.QuestData;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.handler.RequirementHandler;
import lombok.Getter;

@Getter
public class QuestRequirementContext extends PlayerRequirementContext {

    public static final RequirementHandler<QuestRequirementContext, ?> HANDLER = new RequirementHandler<>() {

        @Override
        public BigNumber getRequired(Requirement requirement) {
            throw new UnsupportedOperationException("Must never be called");
        }

        @Override
        public BigNumber getCompleted(QuestRequirementContext context, Requirement requirement) {
            QuestData quest = context.getQuest();
            if (quest == null) {
                return BigNumber.ZERO;
            }

            return quest.getRequirementsProgress()
                    .getOrDefault(requirement.getId(), BigNumber.ZERO);
        }

    };

    private final QuestData quest;

    public QuestRequirementContext(SimulatorPlayer simulatorPlayer, QuestData quest) {
        super(simulatorPlayer);
        this.quest = quest;
    }

}
