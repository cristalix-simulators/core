package dev.matswuuu.simulator.rebirth.listener;

import dev.matswuuu.config.wada.upgradetree.UpgradeTreeCustomizer;
import dev.matswuuu.message.PayloadListener;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.upgradetree.TreeScheme;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class RequestOpenRebirthUpgradeTreePayloadListener implements PayloadListener<Void> {

    private final UpgradeTreeCustomizer upgradeTreeCustomizer;

    public RequestOpenRebirthUpgradeTreePayloadListener(UpgradeTreeCustomizer upgradeTreeCustomizer) {
        this.upgradeTreeCustomizer = upgradeTreeCustomizer;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:reborn-tree-r";
    }

    @Override
    public void onMessage(@NotNull Player player, Void payload) {
        TreeScheme tree = upgradeTreeCustomizer.getTree("rebirth");
        tree.send(player);
        tree.openMenu(player);
    }

}
