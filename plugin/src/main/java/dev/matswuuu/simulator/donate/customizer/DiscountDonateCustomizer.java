package dev.matswuuu.simulator.donate.customizer;

import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.wada.menu.donate.DonateObjectCustomizer;
import dev.matswuuu.wada.menu.donate.data.DonateObject;
import dev.matswuuu.wada.menu.donate.data.TagData;
import dev.matswuuu.wada.menu.donate.data.item.DonateItemData;
import org.bukkit.entity.Player;

public class DiscountDonateCustomizer implements DonateObjectCustomizer {

    private final DonateService donateService;

    public DiscountDonateCustomizer(DonateService donateService) {
        this.donateService = donateService;
    }

    @Override
    public boolean customize(Player player, DonateObject donateObject) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        double discount = donateService.getDiscount(simulatorPlayer);
        if (discount == 0) {
            return false;
        }

        TagData discountTag = new TagData()
                .setEmoji((int) (discount * 100) + "%")
                .setText(SimulatorI18n.of(SimulatorI18n.DONATE_DISCOUNT_LABEL))
                .setTooltip(SimulatorI18n.of(SimulatorI18n.DONATE_DISCOUNT_LABEL));

        if (donateObject instanceof DonateItemData donateItemData) {
            donateItemData.setDiscount(discount);
            donateItemData.getTags().add(discountTag);
            return true;
        }

        return false;
    }

}
