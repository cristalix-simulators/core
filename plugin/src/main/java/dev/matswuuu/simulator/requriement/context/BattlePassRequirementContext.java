package dev.matswuuu.simulator.requriement.context;

import dev.matswuuu.simulator.battlepass.config.BattlePassQuest;
import dev.matswuuu.simulator.battlepass.config.BattlePassQuestCategory;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.Getter;

@Getter
public class BattlePassRequirementContext extends PlayerRequirementContext {

    private final BattlePassQuestCategory category;
    private final BattlePassQuest quest;

    public BattlePassRequirementContext(SimulatorPlayer player) {
        this(player, null, null);
    }

    public BattlePassRequirementContext(SimulatorPlayer player, BattlePassQuest quest) {
        this(player, null, quest);
    }

    public BattlePassRequirementContext(SimulatorPlayer player,
                                        BattlePassQuestCategory category,
                                        BattlePassQuest quest) {
        super(player);
        this.category = category;
        this.quest = quest;
    }

}
