package dev.matswuuu.simulator.upgradetree.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.upgradetree.UpgradeTreePayload;
import dev.matswuuu.simulator.upgradetree.UpgradeTreeService;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class UpgradeTreeNodeUpgradeListener implements PayloadListener<UpgradeTreePayload> {

    private final UpgradeTreeService upgradeTreeService;

    public UpgradeTreeNodeUpgradeListener(UpgradeTreeService upgradeTreeService) {
        this.upgradeTreeService = upgradeTreeService;
    }

    @Override
    public @NotNull String getChannel() {
        return UpgradeTreePayload.UPGRADE_REQUEST_CHANNEL;
    }

    @Override
    public void onMessage(@NotNull Player player, UpgradeTreePayload payload) {
        upgradeTreeService.upgrade(player, payload.getNodeId());
    }

}