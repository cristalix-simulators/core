package dev.matswuuu.simulator.upgradetree.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.upgradetree.UpgradeTreePayload;
import dev.matswuuu.simulator.upgradetree.UpgradeTreeService;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class UpgradeTreeResetListener implements PayloadListener<UpgradeTreePayload> {

    private final UpgradeTreeService upgradeTreeService;

    public UpgradeTreeResetListener(UpgradeTreeService upgradeTreeService) {
        this.upgradeTreeService = upgradeTreeService;
    }

    @Override
    public @NotNull String getChannel() {
        return UpgradeTreePayload.RESET_REQUEST_CHANNEL;
    }

    @Override
    public void onMessage(@NotNull Player player, UpgradeTreePayload payload) {
        upgradeTreeService.reset(player);
    }

}