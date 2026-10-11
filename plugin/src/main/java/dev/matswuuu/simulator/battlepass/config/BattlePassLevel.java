package dev.matswuuu.simulator.battlepass.config;

import dev.matswuuu.simulator.battlepass.tooltip.TooltipProvider;
import dev.matswuuu.simulator.reward.config.Reward;
import gg.cristalix.wada.common.menu.tooltip.Tooltip;
import gg.cristalix.wada.component.menu.battlepass.data.reward.RewardTier;
import gg.cristalix.wada.component.menu.battlepass.data.reward.RewardType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

@Data
public class BattlePassLevel {

    @Positive
    private int requiredXp;

    @NotNull
    private RewardType rewardType;
    private List<@Valid BattlePassReward> rewards = Collections.emptyList();

    @NotNull
    private RewardType premiumRewardType;
    private List<@Valid BattlePassReward> premiumRewards = Collections.emptyList();

    private List<Reward> getRewards() {
        return rewards.stream()
                .map(BattlePassReward::getReward)
                .toList();
    }

    public List<BattlePassReward> getUIRewards() {
        return rewards;
    }

    private List<Reward> getPremiumRewards() {
        return premiumRewards.stream()
                .map(BattlePassReward::getReward)
                .toList();
    }

    public List<BattlePassReward> getUIPremiumRewards() {
        return premiumRewards;
    }

    public List<Reward> getRewards(boolean premium) {
        return premium ? getPremiumRewards() : getRewards();
    }

    public Reward getReward(boolean premium, int index) {
        return getRewards(premium).get(index);
    }

    public List<Reward> getAllRewards(boolean premium) {
        List<Reward> allRewards = new ArrayList<>(getRewards());
        if (premium) {
            allRewards.addAll(getPremiumRewards());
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
        return getPremiumRewards().contains(targetReward);
    }

}
