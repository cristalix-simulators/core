package dev.matswuuu.simulator.game;

import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.player.SimulatorPlayer;

public class GameObjectSorterDonateProcessor implements DonateProcessor<SimulatorPlayer, Void> {

    private static final String DONATE_ID = "game-object-sorter";

    @Override
    public boolean supports(SimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        return purchaseData.id().equals(DONATE_ID);
    }

}
