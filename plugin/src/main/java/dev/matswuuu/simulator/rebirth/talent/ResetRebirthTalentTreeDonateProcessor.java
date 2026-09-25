package dev.matswuuu.simulator.rebirth.talent;

import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.PlayerRebirthStore;

public class ResetRebirthTalentTreeDonateProcessor
        implements DonateProcessor<SimulatorPlayer, Void> {

    public static final String DONATE_ID = "reset-rebirth-talent-tree";

    private final TalentService talentService;

    public ResetRebirthTalentTreeDonateProcessor(TalentService talentService) {
        this.talentService = talentService;
    }

    @Override
    public boolean supports(SimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        return purchaseData.id().equals(DONATE_ID);
    }

    @Override
    public PurchaseStatus canPurchase(SimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        PlayerRebirthStore rebirthStore = simulatorPlayer.getRebirthStore();
        if (rebirthStore.getTotalSpend() == 0) {
            return PurchaseStatus.denied("§cДерево не имеет ни одного использованного улучшения!");
        }  else {
            return PurchaseStatus.allowed();
        }
    }

    @Override
    public void process(SimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        talentService.resetTree(simulatorPlayer);
    }

}
