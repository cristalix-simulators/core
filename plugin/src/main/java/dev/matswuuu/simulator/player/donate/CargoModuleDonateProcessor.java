package dev.matswuuu.simulator.player.donate;

import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.game.perk.PerkService;
import dev.matswuuu.simulator.player.SimulatorPlayer;

public class CargoModuleDonateProcessor implements DonateProcessor<SimulatorPlayer, Void> {

    public static final String ID = "cargo-module";

    private final PerkService perkService;

    public CargoModuleDonateProcessor(PerkService perkService) {
        this.perkService = perkService;
    }

    @Override
    public boolean supports(SimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        return purchaseData.id().equals(ID);
    }

    @Override
    public void process(SimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        perkService.initializePerks(simulatorPlayer);
    }

}
