package dev.matswuuu.simulator.battlepass;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.battlepass.config.BattlePassConfig;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.player.SimulatorPlayer;

import java.util.UUID;

public class BattlePassGiftPremiumDonateProcessor
        implements DonateProcessor<SimulatorPlayer, BattlePassGiftPremiumDonateProcessor.Data> {

    public static final String ID = "gift-battle-pass";

    private final BattlePassService battlePassService;

    public BattlePassGiftPremiumDonateProcessor(BattlePassService battlePassService) {
        this.battlePassService = battlePassService;
    }

    @Override
    public boolean supports(SimulatorPlayer simulatorPlayer,
                            PurchaseData<Data> purchaseData) {
        return ID.equals(purchaseData.id());
    }

    @Override
    public void process(SimulatorPlayer simulatorPlayer,
                        PurchaseData<Data> purchaseData) {
        battlePassService.giftBattlePass(purchaseData.data().targetId());
    }

    public record Data(UUID targetId) {

    }

}
