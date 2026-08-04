package dev.matswuuu.simulator.upgradetree.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.upgradetree.UpgradeTreeService;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class OpenUpgradeTreeListener implements PayloadListener<Void> {

    private final UpgradeTreeService upgradeTreeService;

    public OpenUpgradeTreeListener(UpgradeTreeService upgradeTreeService) {
        this.upgradeTreeService = upgradeTreeService;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:reborn-tree-r";
    }

    @Override
    public void onMessage(@NotNull Player player, Void payload) {
        upgradeTreeService.open(player);
    }

}