package dev.matswuuu.simulator.battlepass;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.battlepass.config.BattlePassConfig;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.player.SimulatorPlayer;

/**
 * Grants the levels a battle pass level skip buys.
 *
 * <p>The skip is validated by {@code BattlePassSkipLevelEventListener} before the purchase is even
 * started, and that listener is the one that reports {@code MAX_LEVEL_REACHED} and
 * {@code INTERNAL_ERROR} to the client — a processor cannot set those results. So this class does not
 * re-check: by the time {@link #process} runs the skip is known to fit, and re-checking here would
 * only turn a "you are already at the last level" into an "insufficient funds" the player cannot act
 * on.
 *
 * <p>The count is the number of levels, not a quantity of the product: the listener passes
 * {@code event.getLevelsToSkip()} as the purchase count, so one purchase of this id with count 3 is
 * three levels.
 */
public class BattlePassSkipLevelDonateProcessor implements DonateProcessor<SimulatorPlayer, Void> {

    public static final String ID = "battle-pass-level-skip";

    private final ConfigSupplier<BattlePassConfig> battlePassConfig;

    public BattlePassSkipLevelDonateProcessor(ConfigSupplier<BattlePassConfig> battlePassConfig) {
        this.battlePassConfig = battlePassConfig;
    }

    @Override
    public boolean supports(SimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        return ID.equals(purchaseData.id());
    }

    @Override
    public void process(SimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        int levelsToSkip = purchaseData.count();
        if (levelsToSkip <= 0) {
            return;
        }

        BattlePassConfig config = battlePassConfig.get();
        PlayerBattlePassStore battlePassStore = simulatorPlayer.getBattlePassStore();

        // Capped rather than trusted: a level past the last configured one has no entry behind it, and
        // BattlePassMenu reads the current level out of that same list.
        int maxLevel = config.getLevels().size();
        battlePassStore.setLevel(Math.min(battlePassStore.getLevel() + levelsToSkip, maxLevel));
    }

}
