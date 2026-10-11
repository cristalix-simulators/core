package dev.matswuuu.simulator.donate;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.donate.config.DonateBundle;
import dev.matswuuu.simulator.donate.config.DonateConfig;
import dev.matswuuu.simulator.player.SimulatorPlayer;

import java.util.Optional;

public class BundleDonateProcessor implements DonateProcessor<SimulatorPlayer, Void> {

    private final DonateService donateService;
    private final ConfigSupplier<DonateConfig> donateConfig;

    public BundleDonateProcessor(DonateService donateService,
                                 ConfigSupplier<DonateConfig> donateConfig) {
        this.donateService = donateService;
        this.donateConfig = donateConfig;
    }

    private Optional<DonateBundle> getBundle(String bundleId) {
        return donateConfig.get().getBundles().stream()
                .filter(bundle -> bundle.getId().equals(bundleId))
                .findFirst();
    }

    @Override
    public boolean supports(SimulatorPlayer simulatorPlayer,
                            PurchaseData<Void> purchaseData) {
        return getBundle(purchaseData.id()).isPresent();
    }

    @Override
    public void process(SimulatorPlayer simulatorPlayer,
                            PurchaseData<Void> purchaseData) {
        DonateBundle bundle = getBundle(purchaseData.id()).orElseThrow();
        bundle.getProducts().forEach((productId, quantity) ->
            donateService.processPurchase(simulatorPlayer,
                    new PurchaseData<>(productId, quantity * purchaseData.count(), null, null))
        );
    }

}
