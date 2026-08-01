package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.lootbox.config.LootBoxConfig;
import dev.matswuuu.simulator.player.SimulatorPlayer;

import java.util.Set;

public class LootBoxDonateProcessor implements DonateProcessor<SimulatorPlayer, Void> {

    private static final Set<String> IDS = Set.of(
            LootBoxConfig.X3_OPEN_ID,
            LootBoxConfig.X5_OPEN_ID,
            LootBoxConfig.FAST_OPEN_ID,
            LootBoxConfig.AUTO_OPEN_ID
    );

    private final LootBoxService lootBoxService;

    public LootBoxDonateProcessor(LootBoxService lootBoxService) {
        this.lootBoxService = lootBoxService;
    }

    @Override
    public boolean process(SimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        String donateProductId = purchaseData.id();
        if (IDS.contains(donateProductId)) return true;

        return lootBoxService.getLootBoxes().stream()
                .anyMatch(lootBox -> lootBox.isDonate() && lootBox.getDonateProductId().equals(donateProductId));
    }

}
