package dev.matswuuu.simulator.lootbox.listener;

import com.google.common.collect.Multimap;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.lootbox.LootBoxService;
import dev.matswuuu.simulator.lootbox.PlayerLootBoxStore;
import dev.matswuuu.simulator.lootbox.payload.BanLootBoxRewardPayload;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

public class BanLootBoxRewardPayloadListener implements PayloadListener<BanLootBoxRewardPayload> {

    private final LootBoxService lootBoxService;

    public BanLootBoxRewardPayloadListener(LootBoxService lootBoxService) {
        this.lootBoxService = lootBoxService;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:lb-ban-rew";
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull BanLootBoxRewardPayload payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String lootBoxId = payload.getLootBoxId();
        String rewardId = payload.getRewardId();
        boolean banned = payload.isBanned();

        lootBoxService.getLootBox(lootBoxId).ifPresent(_ -> {
            PlayerLootBoxStore lootBoxStore = simulatorPlayer.getLootBoxStore();
            Multimap<String, String> bannedRewards = lootBoxStore.getBannedRewards();
            if (banned) {
                bannedRewards.put(lootBoxId, rewardId);
            } else {
                bannedRewards.remove(lootBoxId, rewardId);
            }
        });
    }

}
