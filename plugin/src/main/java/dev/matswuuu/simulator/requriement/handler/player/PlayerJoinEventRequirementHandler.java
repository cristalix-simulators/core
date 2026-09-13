package dev.matswuuu.simulator.requriement.handler.player;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.statistics.StatisticsKey;
import dev.matswuuu.simulator.requriement.config.JoinEventRequirement;
import dev.matswuuu.simulator.requriement.handler.RequirementHandler;
import dev.matswuuu.simulator.util.Description;

public class PlayerJoinEventRequirementHandler
        implements RequirementHandler<SimulatorPlayer, JoinEventRequirement> {

    @Override
    public BigNumber getRequired(JoinEventRequirement requirement) {
        return new BigNumber(Math.max(1, requirement.getTimes()));
    }

    @Override
    public BigNumber getCompleted(SimulatorPlayer target,
                                  JoinEventRequirement requirement) {
//        String key = requirement.getEventId() != null
//                ? StatisticsKey.joinedEvent(requirement.getEventId())
//                : StatisticsKey.JOINED_EVENTS_TOTAL;
//        return target.getStatistic(key);
        return BigNumber.ZERO;
    }

    @Override
    public Description getDescription(SimulatorPlayer target,
                                      JoinEventRequirement requirement) {
        int times = Math.max(1, requirement.getTimes());
        BigNumber completed = getCompleted(target, requirement);
        if (requirement.getEventId() != null) {
            return Description.builder()
                    .displayName("Участвуйте в событии «%s» %s раз".formatted(
                            requirement.getEventId(), times))
                    .info("Участий %s из %s".formatted(completed.getFormatted(), times))
                    .build();
        }
        return Description.builder()
                .displayName("Участвуйте в событиях %s раз".formatted(times))
                .info("Участий %s из %s".formatted(completed.getFormatted(), times))
                .build();
    }

}
