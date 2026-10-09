package dev.matswuuu.simulator.donate.listener;

import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.visual.donate.DonateButtonManager;
import dev.matswuuu.wada.event.donate.PlayerDonateEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerDonateEventListener implements Listener {

    private final DonateService donateService;
    private final DonateButtonManager donateButtonManager;

    public PlayerDonateEventListener(DonateService donateService,
                                     DonateButtonManager donateButtonManager) {
        this.donateService = donateService;
        this.donateButtonManager = donateButtonManager;
    }

    @EventHandler
    public void onPlayerDonate(PlayerDonateEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String key = event.getKey();
        int amount = event.getAmount();

        var future = donateService.proceedPurchase(simulatorPlayer, key, amount)
                .thenApply(invoiceResult -> invoiceResult.isSuccess() ?
                        PlayerDonateEvent.Result.SUCCESS : PlayerDonateEvent.Result.FAIL);
        event.setResult(future);

        donateButtonManager.updateButtons(simulatorPlayer);
    }

}
