package dev.matswuuu.simulator.battlepass.config;

import dev.matswuuu.simulator.reward.config.Reward;
import gg.cristalix.wada.component.menu.battlepass.data.reward.RewardType;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class BattlePassLevel {

    @Positive
    private int requiredXp;

    @NotNull
    private RewardType rewardType;
    @NotEmpty
    private List<Reward> rewards;

    @NotNull
    private RewardType premiumRewardType;
    @NotEmpty
    private List<Reward> premiumRewards;

    public List<Reward> getRewards(boolean premium) {
        return premium ? premiumRewards : rewards;
    }

    public Reward getReward(boolean premium, int index) {
        return getRewards(premium).get(index);
    }

    public List<Reward> getAllRewards(boolean premium) {
        List<Reward> allRewards = new ArrayList<>(rewards);
        if (premium) {
            allRewards.addAll(premiumRewards);
        }
        return allRewards;
    }

    public int getRewardIndex(Reward targetReward) {
        List<Reward> allRewards = getAllRewards(true);
        for (int i = 0; i < allRewards.size(); i++) {
            Reward reward = allRewards.get(i);
            if (targetReward == reward) {
                return i;
            }
        }

        return -1;
    }

    public boolean isPremium(Reward targetReward) {
        return premiumRewards.contains(targetReward);
    }

}
