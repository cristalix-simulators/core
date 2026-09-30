package dev.matswuuu.simulator.battlepass;

import com.google.common.collect.Table;
import dev.matswuuu.simulator.battlepass.config.BattlePassQuest;
import dev.matswuuu.simulator.battlepass.config.BattlePassQuestCategory;
import dev.matswuuu.simulator.guide.GuideRequirementContext;
import dev.matswuuu.simulator.guide.GuideService;
import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.listener.AbstractRequirementListener;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;

public class BattlePassRequirementDelegateListener
        implements AbstractRequirementListener.Delegate<BattlePassRequirementContext> {

    private final BattlePassService battlePassService;

    public BattlePassRequirementDelegateListener(BattlePassService battlePassService) {
        this.battlePassService = battlePassService;
    }

    @Override
    public Collection<Requirement> getRequirements(BattlePassRequirementContext context) {
        SimulatorPlayer simulatorPlayer = context.getSimulatorPlayer();
        PlayerBattlePassStore battlePassStore = simulatorPlayer.getBattlePassStore();
        Table<String, String, BigNumber> questProgress = battlePassStore.getQuestProgress();

        Collection<Requirement> requirements = new ArrayList<>();
        for (String categoryId : questProgress.columnKeySet()) {
            for (String questId : questProgress.rowKeySet()) {
                BattlePassQuest quest = battlePassService.getQuest(categoryId, questId);
                requirements.add(quest.getRequirement());
            }
        }

        return requirements;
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
