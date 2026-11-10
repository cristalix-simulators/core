package dev.matswuuu.simulator.achievement;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.listener.AbstractRequirementListener;

import java.util.Collection;
import java.util.Set;

public class AchievementRequirementDelegateListener
        implements AbstractRequirementListener.Delegate<AchievementRequirementContext> {

    @Override
    public Collection<Requirement> getRequirements(AchievementRequirementContext context) {
        return Set.of(context.getDefinition().getRequirement());
    }

    @Override
    public void addProgress(AchievementRequirementContext context,
                            Requirement requirement,
                            BigNumber count) {
        SimulatorPlayer simulatorPlayer = context.getSimulatorPlayer();
        simulatorPlayer.getAchievementStore().addProgress(context.getDefinition().getKey(), count);
    }

}
