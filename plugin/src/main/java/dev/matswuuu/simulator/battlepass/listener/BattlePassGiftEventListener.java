package dev.matswuuu.simulator.battlepass.listener;

import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import gg.cristalix.wada.component.menu.battlepass.event.gift.PlayerBattlePassGiftEvent;
import gg.cristalix.wada.component.menu.battlepass.event.gift.PlayerBattlePassOpenGiftEvent;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

@Slf4j
public class BattlePassGiftEventListener implements Listener {

    private final DonateService donateService;

    public BattlePassGiftEventListener(DonateService donateService) {
        this.donateService = donateService;
    }

    @EventHandler
    public void onPlayerBattlePassOpenGift(PlayerBattlePassOpenGiftEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();

        donateService.getBalance(simulatorPlayer)
                .thenAccept(balance -> event.setPlayerBalance(balance.getCrystals() + balance.getCoins()))
                .exceptionally(e -> {
                    log.error("Failed to get balance", e);
                    return null;
                });
        event.setResult(PlayerBattlePassOpenGiftEvent.OpenResult.ACCESS);
    }

    @EventHandler
    public void onPlayerBattlePassGift(PlayerBattlePassGiftEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String recipient = event.getRecipient();

        if (player.getName().equals(recipient)) {
            event.setResult(PlayerBattlePassGiftEvent.GiftResult.CANNOT_GIFT_TO_SELF);
            return;
        }

        // todo: finish logic
    }

}
