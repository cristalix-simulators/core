package dev.matswuuu.simulator.rebirth.talent.listener;

import dev.matswuuu.simulator.rebirth.talent.TalentService;
import gg.cristalix.wada.component.menu.talent.event.PlayerTalentRefundEvent;
import gg.cristalix.wada.component.menu.talent.event.PlayerTalentResetEvent;
import gg.cristalix.wada.component.menu.talent.event.PlayerTalentUpgradeEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class TalentStateSyncListener implements Listener {

    private final TalentService talentService;

    public TalentStateSyncListener(TalentService talentService) {
        this.talentService = talentService;
    }

    @EventHandler
    public void onUpgrade(PlayerTalentUpgradeEvent event) {
        talentService.sync(event.getPlayer());
    }

    @EventHandler
    public void onRefund(PlayerTalentRefundEvent event) {
        talentService.sync(event.getPlayer());
    }

    @EventHandler
    public void onReset(PlayerTalentResetEvent event) {
        talentService.persistReset(event.getPlayer());
    }

}
