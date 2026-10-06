package dev.matswuuu.simulator.battlepass;

import com.google.common.collect.Table;
import dev.matswuuu.simulator.battlepass.config.BattlePassQuest;
import dev.matswuuu.simulator.battlepass.config.BattlePassQuestCategory;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.listener.AbstractRequirementListener;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Set;

public class BattlePassRequirementDelegateListener
        implements AbstractRequirementListener.Delegate<BattlePassRequirementContext> {

    @Override
    public Collection<Requirement> getRequirements(BattlePassRequirementContext context) {
        BattlePassQuest quest = context.getQuest();
        return Set.of(quest.getRequirement());
    }

    @Override
    public void addProgress(BattlePassRequirementContext context,
                            Requirement requirement,
                            BigNumber count) {
        SimulatorPlayer simulatorPlayer = context.getSimulatorPlayer();
        BattlePassQuestCategory category = context.getCategory();
        BattlePassQuest quest = context.getQuest();

        PlayerBattlePassStore battlePassStore = simulatorPlayer.getBattlePassStore();
        battlePassStore.addProgress(
                category.getId(),
                quest.getRequirement().getId(),
                count
        );
    }

}
