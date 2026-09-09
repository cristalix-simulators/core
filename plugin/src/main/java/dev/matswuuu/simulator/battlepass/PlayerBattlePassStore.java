package dev.matswuuu.simulator.battlepass;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.reward.config.Reward;
import lombok.Data;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

@Data
public class PlayerBattlePassStore {

    /**
     * row = BattlePassQuestCategory#getId()
     * column = Requirement#getId()
     * value = progress
     */
    private Table<String, String, BigNumber> questProgress = HashBasedTable.create();
    private Set<String> claimedRewards = new HashSet<>();
    private int level = 1;
    private int xp;
    private boolean premium;

    public BigNumber getProgress(String categoryId, String requirementId) {
        BigNumber progress = questProgress.get(categoryId, requirementId);
        return progress == null ? BigNumber.ZERO : progress;
    }

    public void addProgress(String categoryId, String requirementId, BigNumber amount) {
        BigNumber progress = questProgress.get(categoryId, requirementId);
        if (progress == null) {
            questProgress.put(categoryId, requirementId, amount.copy());
        } else {
            progress.add(amount);
        }
    }

    public boolean isClaimed(String rewardId) {
        return claimedRewards.contains(rewardId);
    }

    public boolean isAnyClaimed(Collection<Reward> rewards) {
        return rewards.stream().anyMatch(reward -> isClaimed(reward.getId()));
    }

    public void addClaimedReward(String rewardId) {
        if (isClaimed(rewardId)) {
            throw new IllegalStateException("Already claimed: %s".formatted(rewardId));
        }
        claimedRewards.add(rewardId);
    }

}
