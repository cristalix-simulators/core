package dev.matswuuu.simulator.donate;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;

import java.util.Map;

public class RezonitDonateProcessor implements DonateProcessor<SimulatorPlayer, Void> {

    public static final String REZONIT_PRODUCT_ID = "rezonit";

    private final SimulatorPlayerService<?> playerService;

    public RezonitDonateProcessor(SimulatorPlayerService<?> playerService) {
        this.playerService = playerService;
    }

    @Override
    public boolean supports(SimulatorPlayer simulatorPlayer,
                            PurchaseData<Void> purchaseData) {
        return REZONIT_PRODUCT_ID.equals(purchaseData.id());
    }

    @Override
    public void process(SimulatorPlayer simulatorPlayer,
                        PurchaseData<Void> purchaseData) {
        playerService.addItems(simulatorPlayer, Map.of(REZONIT_PRODUCT_ID, purchaseData.count()));
    }

}
