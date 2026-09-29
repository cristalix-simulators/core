package dev.matswuuu.simulator.battlepass.listener;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.battlepass.PlayerBattlePassStore;
import dev.matswuuu.simulator.battlepass.config.BattlePassConfig;
import dev.matswuuu.simulator.battlepass.config.BattlePassLevel;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.reward.RewardService;
import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.util.RandomUtils;
import gg.cristalix.wada.component.menu.battlepass.event.reward.PlayerBattlePassClaimAllRewardsEvent;
import gg.cristalix.wada.component.menu.battlepass.event.reward.PlayerBattlePassRewardClaimEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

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
        for (int i = 1; i <= battlePassStore.getLevel(); i++) {
            BattlePassLevel level = levels.get(i);

            var availableRewards = level.getAllRewards(premium).stream()
                    .filter(reward -> !battlePassStore.isClaimed(reward.getId()))
                    .toList();
            if (availableRewards.isEmpty()) {
                continue;
            }

            switch (level.getRewardType()) {
                case PICKED -> { // I don't see any sense in this
                    claimedRewards.addAll(giveRewards(simulatorPlayer, i, level, availableRewards));
                }
                case RANDOM -> {
                    Reward reward = RandomUtils.choice(availableRewards);
                    claimedRewards.addAll(giveRewards(simulatorPlayer, i, level, Set.of(reward)));
                }
                case DIRECT -> {
                    claimedRewards.addAll(giveRewards(simulatorPlayer, i, level, availableRewards));
                }
                case SELECT -> {
                    tiersRequiringSelection.add(i);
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
        BattlePassLevel levelProperties = config.getLevels().get(level);
        List<Reward> rewards = levelProperties.getRewards(premiumReward);

        switch (premiumReward ? levelProperties.getPremiumRewardType() : levelProperties.getRewardType()) {
            case RANDOM -> {
                if (battlePassStore.isAnyClaimed(rewards)) {
                    event.setResult(PlayerBattlePassRewardClaimEvent.ClaimResult.ALREADY_CLAIMED);
                    return;
                }

                Reward reward = RandomUtils.choice(rewards);
                rewardService.reward(Set.of(reward), simulatorPlayer);
            }
            case DIRECT, PICKED -> {
                rewardService.reward(rewards, simulatorPlayer);
            }
            case SELECT -> {
                Reward reward = levelProperties.getReward(premiumReward, rewardIndex);
                if (reward == null) {
                    event.setResult(PlayerBattlePassRewardClaimEvent.ClaimResult.INTERNAL_ERROR);
                    return;
                }
                if (battlePassStore.isClaimed(reward.getId())) {
                    event.setResult(PlayerBattlePassRewardClaimEvent.ClaimResult.ALREADY_CLAIMED);
                    return;
                }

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
