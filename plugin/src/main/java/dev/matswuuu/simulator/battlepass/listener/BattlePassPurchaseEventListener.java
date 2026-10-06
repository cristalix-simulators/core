package dev.matswuuu.simulator.battlepass.listener;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.wada.battlepass.BattlePassProperties;
import dev.matswuuu.simulator.battlepass.BattlePassPremiumDonateProcessor;
import dev.matswuuu.simulator.battlepass.PlayerBattlePassStore;
import dev.matswuuu.simulator.battlepass.config.BattlePassConfig;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import gg.cristalix.wada.component.menu.battlepass.event.purchase.PlayerBattlePassOpenPurchaseEvent;
import gg.cristalix.wada.component.menu.battlepass.event.purchase.PlayerBattlePassPuchaseEvent;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

@Slf4j
public class BattlePassPurchaseEventListener implements Listener {

    private final DonateService donateService;
    private final ConfigSupplier<BattlePassConfig> battlePassConfig;

    public BattlePassPurchaseEventListener(DonateService donateService,
                                           ConfigSupplier<BattlePassConfig> battlePassConfig) {
        this.donateService = donateService;
        this.battlePassConfig = battlePassConfig;
    }

    @EventHandler
    public void onPlayerBattlePassOpenPurchase(PlayerBattlePassOpenPurchaseEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();

        BattlePassConfig config = battlePassConfig.get();
        BattlePassProperties menu = config.getMenu();
        event.setSettings(menu.getPurchaseModalSettings().toSettings());

        donateService.getBalance(simulatorPlayer)
                .thenAccept(balance -> event.setPlayerBalance(balance.getCrystals() + balance.getCoins()))
                .exceptionally(e -> {
                    log.error("Failed to get balance", e);
                    return null;
                });

        event.setResult(PlayerBattlePassOpenPurchaseEvent.OpenResult.ACCESS);
    }

    @EventHandler
    public void onPlayerBattlePassPurchase(PlayerBattlePassPuchaseEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();

        PlayerBattlePassStore battlePassStore = simulatorPlayer.getBattlePassStore();
        if (battlePassStore.isPremium()) {
            event.setResult(PlayerBattlePassPuchaseEvent.PurchaseResult.ALREADY_PURCHASED);
            return;
        }

        String productId;
        switch (event.getPurchaseType()) {
            case REGULAR -> productId = BattlePassPremiumDonateProcessor.PREMIUM_ID;
            case SPECIAL -> productId = BattlePassPremiumDonateProcessor.SPECIAL_ID;
            default -> {
                event.setResult(PlayerBattlePassPuchaseEvent.PurchaseResult.INTERNAL_ERROR);
                return;
            }
        }

        // The premium flag and the special pass's extra levels are granted by
        // BattlePassPremiumDonateProcessor, not here. This handler only decides which product the
        // purchase type names and reports the outcome; doing the grant itself would leave the pass
        // sold two different ways depending on which screen the player bought it from.
        donateService.proceedPurchase(simulatorPlayer, productId, 1, null)
                .thenApply(result -> {
                    if (result.isSuccess()) {
                        event.setResult(PlayerBattlePassPuchaseEvent.PurchaseResult.SUCCESS);
                    } else {
                        event.setResult(PlayerBattlePassPuchaseEvent.PurchaseResult.INSUFFICIENT_FUNDS);
                    }
                    return result;
                })
                .exceptionally(e -> {
                    event.setResult(PlayerBattlePassPuchaseEvent.PurchaseResult.INTERNAL_ERROR);
                    log.error("Failed to proceed battle pass purchase", e);
                    return null;
                });
    }

}
