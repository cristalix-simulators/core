package dev.matswuuu.simulator.battlepass;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.battlepass.config.BattlePassConfig;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.player.SimulatorPlayer;

/**
 * Grants the premium battle pass, and the extra levels the special pass sells alongside it.
 *
 * <p>Both ids land here because the pass is one thing the player ends up with: the special pass is
 * the same premium flag plus a bundle of levels, so splitting them over two processors would mean two
 * places that each have to know the other one still has to run. What distinguishes them is read from
 * {@link #SPECIAL_ID} alone, so an id added to this class without a bundle stays the plain pass.
 *
 * <p>The grant lives here rather than in the listener that started the purchase, because the listener
 * is only one of the ways in: {@code DonateService#processPurchase} runs this after billing succeeds,
 * so a purchase driven from anywhere else grants exactly what the modal grants.
 *
 * <p>The extra levels are capped at the last configured level. Adding them uncapped would let a
 * player who buys the special pass near the end of a season store a level no configured level backs,
 * and {@code BattlePassMenu} reads the current level out of that same list — a level past its end
 * would turn opening the menu into an index out of bounds.
 */
public class BattlePassPremiumDonateProcessor implements DonateProcessor<SimulatorPlayer, Void> {

    public static final String PREMIUM_ID = "premium-battle-pass";
    public static final String SPECIAL_ID = "special-battle-pass";

    private final ConfigSupplier<BattlePassConfig> battlePassConfig;

    public BattlePassPremiumDonateProcessor(ConfigSupplier<BattlePassConfig> battlePassConfig) {
        this.battlePassConfig = battlePassConfig;
    }

    @Override
    public boolean supports(SimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        String id = purchaseData.id();
        return PREMIUM_ID.equals(id) || SPECIAL_ID.equals(id);
    }

    /**
     * Premium is a flag on the store rather than a period, so it is bought once and never expires —
     * a player who already has it would be paying for nothing.
     *
     * <p>Denied before billing rather than after, which is what {@link #process} cannot do for itself:
     * the grant is idempotent, so the purchase would otherwise go through and hand out a pass the
     * player already had.
     */
    @Override
    public PurchaseStatus canPurchase(SimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        if (simulatorPlayer.getBattlePassStore().isPremium()) {
            return PurchaseStatus.denied(SimulatorI18n.BATTLEPASS_ALREADY_PREMIUM);
        }
        return PurchaseStatus.allowed();
    }

    @Override
    public void process(SimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        BattlePassConfig config = battlePassConfig.get();
        PlayerBattlePassStore battlePassStore = simulatorPlayer.getBattlePassStore();

        battlePassStore.setPremium(true);

        int additionalLevels = SPECIAL_ID.equals(purchaseData.id()) ? config.getBundleLevels() : 0;
        if (additionalLevels > 0) {
            battlePassStore.setLevel(Math.min(battlePassStore.getLevel() + additionalLevels, config.getLevels().size()));
        }
    }

}
