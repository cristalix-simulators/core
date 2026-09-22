package dev.matswuuu.simulator.rebirth.talent.listener;

import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.PlayerRebirthStore;
import dev.matswuuu.simulator.rebirth.talent.ResetRebirthTalentTreeDonateProcessor;
import dev.matswuuu.simulator.rebirth.talent.TalentService;
import dev.matswuuu.wada.WadaAddons;
import dev.matswuuu.wada.menu.donate.IDonateMenuModule;
import gg.cristalix.wada.component.menu.talent.event.PlayerTalentResetEvent;
import gg.cristalix.wada.component.menu.talent.event.PlayerTalentUpgradeEvent;
import gg.cristalix.wada.component.menu.talent.tree.TalentNode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class RebirthTalentListener implements Listener {

    private final TalentService talentService;

    public RebirthTalentListener(TalentService talentService) {
        this.talentService = talentService;
    }

    @EventHandler
    public void onUpgrade(PlayerTalentUpgradeEvent event) {
        if (!event.getTree().equals(talentService.getTalentTree())) {
            return;
        }

        Player player = event.getPlayer();
        TalentNode node = event.getNode();
        int newRank = event.getNewRank();

        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        talentService.upgradeNode(simulatorPlayer, node.getNodeId(), newRank);
    }

    @EventHandler
    public void onReset(PlayerTalentResetEvent event) {
        if (!event.getTree().equals(talentService.getTalentTree())) {
            return;
        }

        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        PlayerRebirthStore rebirthStore = simulatorPlayer.getRebirthStore();
        if (rebirthStore.getTotalSpend() == 0) {
            NotificationService.fail(simulatorPlayer, "§cДерево не имеет ни одного использованного улучшения!");
            return;
        }

        IDonateMenuModule donateMenu = WadaAddons.get().getMenuManager().getDonateMenu();
        donateMenu.openItem(ResetRebirthTalentTreeDonateProcessor.DONATE_ID, player);
    }

}
