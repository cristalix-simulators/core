package dev.matswuuu.simulator.donate.customizer;

import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.wada.menu.donate.DonateObjectCustomizer;
import dev.matswuuu.wada.menu.donate.data.DonateObject;
import dev.matswuuu.wada.menu.donate.data.TagData;
import dev.matswuuu.wada.menu.donate.data.item.DonateItemData;
import org.bukkit.entity.Player;

public final class BundleAvailabilityDonateCustomizer implements DonateObjectCustomizer {

    private final DonateService donateService;

    public BundleAvailabilityDonateCustomizer(DonateService donateService) {
        this.donateService = donateService;
    }

    @Override
    public boolean customize(Player player, DonateObject donateObject) {
        if (!(donateObject instanceof DonateItemData item)) {
            return false;
        }

        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (simulatorPlayer == null) {
            return false;
        }

        PurchaseStatus status = donateService.getBundlePurchaseStatus(simulatorPlayer, item.getKey());
        if (status.allow()) {
            return false;
        }

        if (donateService.isLimitReached(simulatorPlayer, item.getKey())
                || donateService.isBundleFullyPurchased(simulatorPlayer, item.getKey())) {
            return false;
        }
        item.getTags().add(new TagData()
                .setEmoji("\u2715")
                .setText(SimulatorI18n.of(SimulatorI18n.DONATE_UNAVAILABLE))
                .setTooltip(status.errorMessage()));
        return true;
    }
}
