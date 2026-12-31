package dev.matswuuu.simulator.donate.customizer;

import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.wada.menu.donate.DonateObjectCustomizer;
import dev.matswuuu.wada.menu.donate.data.DonateObject;
import dev.matswuuu.wada.menu.donate.data.TagData;
import dev.matswuuu.wada.menu.donate.data.item.DonateItemData;
import org.bukkit.entity.Player;

import java.util.Map;

public final class BundleDiscountDonateCustomizer implements DonateObjectCustomizer {

    private final DonateService donateService;

    public BundleDiscountDonateCustomizer(DonateService donateService) {
        this.donateService = donateService;
    }

    @Override
    public boolean customize(Player player, DonateObject donateObject) {
        if (!(donateObject instanceof DonateItemData item)) {
            return false;
        }

        Map<Integer, Integer> discounts = donateService.getBundleDiscountPercents(item.getKey());
        if (discounts.isEmpty()) {
            return false;
        }

        String label = SimulatorI18n.of(SimulatorI18n.DONATE_BUNDLE_DISCOUNT_LABEL);
        discounts.forEach((count, discount) -> item.getAmountTags().put(count, new TagData()
                .setEmoji("-" + discount + "%")
                .setText(label)
                .setTooltip(label)));
        return true;
    }

}
