package dev.matswuuu.simulator.game.pet;

import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.game.perk.PerkService;
import dev.matswuuu.simulator.player.SimulatorPlayer;

import java.util.Set;

public class PetDonateProcessor implements DonateProcessor<SimulatorPlayer, Void> {

    private static final Set<String> IDS = Set.of(
            "pet-slot-1",
            "pet-slot-2"
    );

    private final PerkService perkService;

    public PetDonateProcessor(PerkService perkService) {
        this.perkService = perkService;
    }

    @Override
    public boolean supports(SimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        return IDS.contains(purchaseData.id());
    }

    @Override
    public void process(SimulatorPlayer simulatorPlayer,
                            PurchaseData<Void> purchaseData) {
        perkService.initializePerks(simulatorPlayer);
    }

}
