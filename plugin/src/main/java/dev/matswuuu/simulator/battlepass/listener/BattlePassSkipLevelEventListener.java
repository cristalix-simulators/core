package dev.matswuuu.simulator.battlepass.listener;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.battlepass.BattlePassSkipLevelDonateProcessor;
import dev.matswuuu.simulator.battlepass.PlayerBattlePassStore;
import dev.matswuuu.simulator.battlepass.config.BattlePassConfig;
import dev.matswuuu.simulator.battlepass.config.BattlePassLevel;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import gg.cristalix.wada.component.menu.battlepass.event.skip.PlayerBattlePassOpenSkipLevelEvent;
import gg.cristalix.wada.component.menu.battlepass.event.skip.PlayerBattlePassSkipLevelEvent;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.List;

@Slf4j
public class BattlePassSkipLevelEventListener implements Listener {

    private final DonateService donateService;
    private final ConfigSupplier<BattlePassConfig> battlePassConfig;

    public BattlePassSkipLevelEventListener(DonateService donateService,
                                            ConfigSupplier<BattlePassConfig> battlePassConfig) {
        this.donateService = donateService;
        this.battlePassConfig = battlePassConfig;
    }

    @EventHandler
    public void onPlayerBattlePassOpenSkipLevel(PlayerBattlePassOpenSkipLevelEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();

        donateService.getBalance(simulatorPlayer)
                .thenAccept(balance -> event.setPlayerBalance(balance.getCrystals() + balance.getCoins()))
                .exceptionally(e -> {
                    log.error("Failed to get balance", e);
                    return null;
                });
        event.setResult(PlayerBattlePassOpenSkipLevelEvent.OpenResult.ACCESS);
    }

    @EventHandler
    public void onPlayerBattlePassSkipLevel(PlayerBattlePassSkipLevelEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        PlayerBattlePassStore battlePassStore = simulatorPlayer.getBattlePassStore();

        BattlePassConfig config = battlePassConfig.get();
        List<BattlePassLevel> levels = config.getLevels();

        int maxLevel = levels.size();
        if (battlePassStore.getLevel() >= maxLevel) {
            event.setResult(PlayerBattlePassSkipLevelEvent.SkipResult.MAX_LEVEL_REACHED);
            return;
        }

        int levelsToSkip = event.getLevelsToSkip();
        if (battlePassStore.getLevel() + levelsToSkip > levels.size()) {
            event.setResult(PlayerBattlePassSkipLevelEvent.SkipResult.INTERNAL_ERROR);
            return;
        }

        // The levels themselves are granted by BattlePassSkipLevelDonateProcessor, not here. This handler only
        // decides whether the skip fits and reports the outcome; granting it itself would leave the skip
        // applied two different ways depending on which screen the player started it from.
        donateService.proceedPurchase(simulatorPlayer, BattlePassSkipLevelDonateProcessor.ID, levelsToSkip)
                .thenAccept(result -> {
                    if (result.isSuccess()) {
                        event.setResult(PlayerBattlePassSkipLevelEvent.SkipResult.SUCCESS);
                    } else {
                        event.setResult(PlayerBattlePassSkipLevelEvent.SkipResult.INSUFFICIENT_FUNDS);
                    }
                })
                .exceptionally(e -> {
                    log.error("Failed to proceed levels skip", e);
                    return null;
                });
    }

}
