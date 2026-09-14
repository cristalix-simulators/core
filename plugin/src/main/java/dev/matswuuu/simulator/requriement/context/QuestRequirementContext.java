package dev.matswuuu.simulator.requriement.context;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.QuestBranch;
import dev.matswuuu.simulator.quest.QuestData;
import lombok.Getter;

@Getter
public class QuestRequirementContext extends PlayerRequirementContext {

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
