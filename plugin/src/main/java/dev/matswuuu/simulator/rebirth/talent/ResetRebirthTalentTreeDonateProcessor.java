package dev.matswuuu.simulator.rebirth.talent;

import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.player.SimulatorPlayer;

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
    public void process(SimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        talentService.resetTree(simulatorPlayer);
    }

}
