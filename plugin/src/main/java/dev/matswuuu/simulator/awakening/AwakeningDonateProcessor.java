package dev.matswuuu.simulator.awakening;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.awakening.config.AwakeningConfig;
import dev.matswuuu.simulator.awakening.config.AwakeningMachine;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.player.SimulatorPlayer;

import java.util.Objects;

public class AwakeningDonateProcessor implements DonateProcessor<SimulatorPlayer, AwakeningDonateProcessor.AwakeningData> {

    private final AwakeningService awakeningService;
    private final ConfigSupplier<AwakeningConfig> awakeningConfig;

    public AwakeningDonateProcessor(AwakeningService awakeningService,
                                    ConfigSupplier<AwakeningConfig> awakeningConfig) {
        this.awakeningService = awakeningService;
        this.awakeningConfig = awakeningConfig;
    }

    @Override
    public boolean process(SimulatorPlayer simulatorPlayer,
                           PurchaseData<AwakeningData> purchaseData) {
        boolean match = awakeningConfig.get().getMachines().stream()
                .map(AwakeningMachine::getDonateId)
                .anyMatch(purchaseData.id()::equals);
        if (match) {
            AwakeningData awakeningData = purchaseData.data();
            awakeningService.awake(simulatorPlayer, awakeningData.machine(), awakeningData.gameObject());
            return true;
        }

        return false;
    }

    public record AwakeningData(AwakeningMachine machine,
                                IdentifiableGameObject gameObject) {

    }

}
