package dev.matswuuu.simulator.requriement.context;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.PlayerQuestStore;
import dev.matswuuu.simulator.quest.QuestBranch;
import dev.matswuuu.simulator.quest.QuestData;
import dev.matswuuu.simulator.requriement.config.Requirement;
import dev.matswuuu.simulator.requriement.handler.RequirementHandler;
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
            SimulatorPlayer simulatorPlayer = context.getSimulatorPlayer();
            QuestData quest = context.getQuest();
            String questId = quest.getId();
            PlayerQuestStore questStore = simulatorPlayer.getQuestStore();
            return questStore.isCompleted(questId) ? new BigNumber(1) : BigNumber.ZERO;
        }

    };

    private final QuestBranch branch;
    private final QuestData quest;

    public QuestRequirementContext(SimulatorPlayer player) {
        this(player, null, null);
    }

    public QuestRequirementContext(SimulatorPlayer player, QuestData quest) {
        this(player, null, quest);
    }

    public QuestRequirementContext(SimulatorPlayer player, QuestBranch branch, QuestData quest) {
        super(player);
        this.branch = branch;
        this.quest = quest;
    }

}
