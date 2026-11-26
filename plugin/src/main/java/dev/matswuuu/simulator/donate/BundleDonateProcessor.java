package dev.matswuuu.simulator.donate;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.donate.config.DonateBundle;
import dev.matswuuu.simulator.donate.config.DonateConfig;
import dev.matswuuu.simulator.player.SimulatorPlayer;

import java.util.Map;
import java.util.Optional;

public class BundleDonateProcessor implements DonateProcessor<SimulatorPlayer, Void> {

    private final ConfigSupplier<DonateConfig> donateConfig;

    public BundleDonateProcessor(ConfigSupplier<DonateConfig> donateConfig) {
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

    Map<String, Integer> products(String bundleId) {
        return getBundle(bundleId).orElseThrow().getProducts();
    }
}
