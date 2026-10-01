package dev.matswuuu.simulator.reward.config;

import dev.matswuuu.simulator.stat.Stat;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class StatReward extends Reward {

    public static final String TYPE = "stat";

    @NotNull
    private Stat stat;

    @Override
    public boolean isAncestorTo(Reward reward) {
        if (!(reward instanceof StatReward)) return false;
        StatReward statReward = (StatReward) reward;
        if (statReward.getStat().getClass() != stat.getClass()) return false;
        return statReward.getStat().getName().equals(stat.getName());
    }

    @Override
    public boolean isOneTime() {
        return false;
    }

}
