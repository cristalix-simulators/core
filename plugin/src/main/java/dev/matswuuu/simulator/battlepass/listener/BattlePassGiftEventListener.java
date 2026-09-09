package dev.matswuuu.simulator.battlepass.listener;

import dev.matswuuu.simulator.battlepass.BattlePassService;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import gg.cristalix.wada.component.menu.battlepass.event.gift.PlayerBattlePassGiftEvent;
import gg.cristalix.wada.component.menu.battlepass.event.gift.PlayerBattlePassOpenGiftEvent;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import ru.cristalix.core.account.IAccountService;

import java.util.concurrent.CompletableFuture;

@Slf4j
public class BattlePassGiftEventListener implements Listener {

    private final BattlePassService battlePassService;
    private final DonateService donateService;
    private final IAccountService accountService;

    public BattlePassGiftEventListener(BattlePassService battlePassService,
                                       DonateService donateService,
                                       IAccountService accountService) {
        this.battlePassService = battlePassService;
        this.donateService = donateService;
        this.accountService = accountService;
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

        accountService.getUuidByName(recipient)
                .thenCompose(targetId -> {
                    if (targetId == null) {
                        event.setResult(PlayerBattlePassGiftEvent.GiftResult.RECIPIENT_NOT_FOUND);
                        return CompletableFuture.completedFuture(null);
                    }

                    return battlePassService.hasPremium(targetId)
                            .thenCompose(alreadyHas -> {
                                if (alreadyHas) {
                                    event.setResult(PlayerBattlePassGiftEvent.GiftResult.RECIPIENT_ALREADY_HAS);
                                    return CompletableFuture.completedFuture(null);
                                }

                                return donateService.proceedPurchase(simulatorPlayer, "gift-battle-pass", 1)
                                        .thenCompose(result -> {
                                            if (result.isSuccess()) {
                                                return battlePassService.giftBattlePass(targetId);
                                            } else {
                                                return CompletableFuture.completedFuture(false);
                                            }
                                        });
                            });
                })
                .thenAccept(succeed -> {
                    if (succeed != null && succeed) {
                        event.setResult(PlayerBattlePassGiftEvent.GiftResult.SUCCESS);
                    } else {
                        event.setResult(PlayerBattlePassGiftEvent.GiftResult.INTERNAL_ERROR);
                    }
                })
                .exceptionally(e -> {
                    log.error("Failed to gift battle pass", e);
                    return null;
                });
    }

}
