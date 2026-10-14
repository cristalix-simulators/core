package dev.matswuuu.simulator.battlepass.listener;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.battlepass.PlayerBattlePassStore;
import dev.matswuuu.simulator.battlepass.config.BattlePassConfig;
import dev.matswuuu.simulator.battlepass.config.BattlePassLevel;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.reward.RewardService;
import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.util.RandomUtils;
import gg.cristalix.wada.component.menu.battlepass.data.reward.RewardType;
import gg.cristalix.wada.component.menu.battlepass.event.reward.PlayerBattlePassClaimAllRewardsEvent;
import gg.cristalix.wada.component.menu.battlepass.event.reward.PlayerBattlePassRewardClaimEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.*;

public class BattlePassRewardEventListener implements Listener {

    private final RewardService rewardService;
    private final ConfigSupplier<BattlePassConfig> battlePassConfig;

    public BattlePassRewardEventListener(RewardService rewardService,
                                         ConfigSupplier<BattlePassConfig> battlePassConfig) {
        this.rewardService = rewardService;
        this.battlePassConfig = battlePassConfig;
    }

    @EventHandler
    public void onPlayerBattlePassClaimAllRewards(PlayerBattlePassClaimAllRewardsEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        PlayerBattlePassStore battlePassStore = simulatorPlayer.getBattlePassStore();
        boolean premium = battlePassStore.isPremium();

        var claimedRewards = new ArrayList<PlayerBattlePassClaimAllRewardsEvent.ClaimedRewardInfo>();
        List<Integer> tiersRequiringSelection = new ArrayList<>();

        List<BattlePassLevel> levels = battlePassConfig.get().getLevels();
        int lastLevel = Math.min(battlePassStore.getLevel(), levels.size());
        for (int i = 1; i <= lastLevel; i++) {
            BattlePassLevel levelProperties = levels.get(i - 1);

            var availableRewards = levelProperties.getAllRewards(premium).stream()
                    .filter(reward -> !battlePassStore.isClaimed(reward.getId()))
                    .toList();
            if (availableRewards.isEmpty()) {
                continue;
            }

            Set<RewardType> rewardTypes = premium
                    ? EnumSet.of(levelProperties.getRewardType(), levelProperties.getPremiumRewardType())
                    : EnumSet.of(levelProperties.getRewardType());

            for (RewardType rewardType : rewardTypes) {
                switch (rewardType) {
                    case PICKED -> { // I don't see any sense in this
                        markClaimed(battlePassStore, availableRewards);
                        claimedRewards.addAll(giveRewards(simulatorPlayer, i, levelProperties, availableRewards));
                    }
                    case RANDOM -> {
                        if (battlePassStore.isAnyClaimed(availableRewards)) {
                            continue;
                        }
                        Reward reward = RandomUtils.choice(availableRewards);
                        markClaimed(battlePassStore, availableRewards);
                        claimedRewards.addAll(giveRewards(simulatorPlayer, i, levelProperties, Set.of(reward)));
                    }
                    case DIRECT -> {
                        markClaimed(battlePassStore, availableRewards);
                        claimedRewards.addAll(giveRewards(simulatorPlayer, i, levelProperties, availableRewards));
                    }
                    case SELECT -> {
                        tiersRequiringSelection.add(i);
                    }
                }
            }
        }

        boolean hasSelectionTiers = !tiersRequiringSelection.isEmpty();

        // Логика определения результата
        if (claimedRewards.isEmpty()) {
            if (hasSelectionTiers) {
                event.setResult(PlayerBattlePassClaimAllRewardsEvent.ClaimResult.REQUIRES_SELECTION);
            } else {
                event.setResult(PlayerBattlePassClaimAllRewardsEvent.ClaimResult.NO_REWARDS_TO_CLAIM);
            }
        } else {
            event.addAllClaimedRewards(claimedRewards);

            if (hasSelectionTiers) {
                event.setResult(PlayerBattlePassClaimAllRewardsEvent.ClaimResult.PARTIAL_CLAIMED_WITH_SELECTION);
            } else {
                event.setResult(PlayerBattlePassClaimAllRewardsEvent.ClaimResult.SUCCESS);
            }
        }
    }

    private static void markClaimed(PlayerBattlePassStore battlePassStore, Collection<Reward> rewards) {
        rewards.forEach(reward -> battlePassStore.addClaimedReward(reward.getId()));
    }

    private Collection<PlayerBattlePassClaimAllRewardsEvent.ClaimedRewardInfo> giveRewards(SimulatorPlayer simulatorPlayer,
                                                                                           int level,
                                                                                           BattlePassLevel levelProperties,
                                                                                           Collection<Reward> rewards) {
        rewardService.reward(rewards, simulatorPlayer);

        var claimedRewards = new ArrayList<PlayerBattlePassClaimAllRewardsEvent.ClaimedRewardInfo>();
        for (Reward reward : rewards) {
            int rewardIndex = levelProperties.getRewardIndex(reward);
            boolean premiumReward = levelProperties.isPremium(reward);

            claimedRewards.add(
                    new PlayerBattlePassClaimAllRewardsEvent.ClaimedRewardInfo(
                            level, rewardIndex, premiumReward, null
                    )
            );
        }
        return claimedRewards;
    }

    @EventHandler
    public void onPlayerBattlePassClaimedReward(PlayerBattlePassRewardClaimEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        PlayerBattlePassStore battlePassStore = simulatorPlayer.getBattlePassStore();

        int level = event.getLevel();
        int rewardIndex = event.getRewardIndex();
        boolean premiumReward = event.isPremium();

        if (premiumReward && !battlePassStore.isPremium()) {
            event.setResult(PlayerBattlePassRewardClaimEvent.ClaimResult.NO_PREMIUM_PASS);
            return;
        }

        if (level > battlePassStore.getLevel()) {
            event.setResult(PlayerBattlePassRewardClaimEvent.ClaimResult.INSUFFICIENT_LEVEL);
            return;
        }

        BattlePassConfig config = battlePassConfig.get();
        List<BattlePassLevel> levels = config.getLevels();
        if (level < 1 || level > levels.size()) {
            event.setResult(PlayerBattlePassRewardClaimEvent.ClaimResult.INSUFFICIENT_LEVEL);
            return;
        }

        BattlePassLevel levelProperties = levels.get(level - 1);
        List<Reward> rewards = levelProperties.getRewards(premiumReward);

        switch (premiumReward ? levelProperties.getPremiumRewardType() : levelProperties.getRewardType()) {
            case RANDOM -> {
                if (battlePassStore.isAnyClaimed(rewards)) {
                    event.setResult(PlayerBattlePassRewardClaimEvent.ClaimResult.ALREADY_CLAIMED);
                    return;
                }

                Reward reward = RandomUtils.choice(rewards);
                markClaimed(battlePassStore, rewards);
                rewardService.reward(Set.of(reward), simulatorPlayer);
            }
            case DIRECT, PICKED -> {
                if (battlePassStore.isAnyClaimed(rewards)) {
                    event.setResult(PlayerBattlePassRewardClaimEvent.ClaimResult.ALREADY_CLAIMED);
                    return;
                }

                markClaimed(battlePassStore, rewards);
                rewardService.reward(rewards, simulatorPlayer);
            }
            case SELECT -> {
                if (rewardIndex < 0 || rewardIndex >= rewards.size()) {
                    event.setResult(PlayerBattlePassRewardClaimEvent.ClaimResult.INVALID_REWARD_INDEX);
                    return;
                }

                Reward reward = rewards.get(rewardIndex);
                if (battlePassStore.isClaimed(reward.getId())) {
                    event.setResult(PlayerBattlePassRewardClaimEvent.ClaimResult.ALREADY_CLAIMED);
                    return;
                }

                markClaimed(battlePassStore, List.of(reward));
                rewardService.reward(Set.of(reward), simulatorPlayer);
            }
            default -> {
                event.setResult(PlayerBattlePassRewardClaimEvent.ClaimResult.INTERNAL_ERROR);
                return;
            }
        }

        event.setResult(PlayerBattlePassRewardClaimEvent.ClaimResult.SUCCESS);
    }

}
