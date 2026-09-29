package dev.matswuuu.simulator.requirement.context;

import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.battlepass.PlayerBattlePassStore;
import dev.matswuuu.simulator.battlepass.config.BattlePassQuest;
import dev.matswuuu.simulator.battlepass.config.BattlePassQuestCategory;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.handler.RequirementHandler;
import lombok.Getter;

@Getter
public class BattlePassRequirementContext extends PlayerRequirementContext {

    public static final RequirementHandler<BattlePassRequirementContext, ?> HANDLER = new RequirementHandler<>() {

        @Override
        public BigNumber getRequired(Requirement requirement) {
            throw new UnsupportedOperationException("Must never be called");
        }

        @Override
        public BigNumber getCompleted(BattlePassRequirementContext context, Requirement requirement) {
            SimulatorPlayer simulatorPlayer = context.getSimulatorPlayer();
            BattlePassQuestCategory category = context.getCategory();
            PlayerBattlePassStore battlePassStore = simulatorPlayer.getBattlePassStore();
            return battlePassStore.getProgress(category.getId(), requirement.getId());
        }

    };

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
