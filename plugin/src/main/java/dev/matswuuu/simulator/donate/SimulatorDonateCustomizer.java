package dev.matswuuu.simulator.donate;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.wada.menu.donate.DonateObjectCustomizer;
import dev.matswuuu.wada.menu.donate.data.DonateObject;
import dev.matswuuu.wada.menu.donate.data.TagData;
import dev.matswuuu.wada.menu.donate.data.item.DonateItemData;
import org.bukkit.entity.Player;

public class SimulatorDonateCustomizer implements DonateObjectCustomizer {

    private final DonateService donateService;

    public SimulatorDonateCustomizer(DonateService donateService) {
        this.donateService = donateService;
    }

    private boolean customizeDiscount(SimulatorPlayer simulatorPlayer, DonateObject donateObject) {
        double discount = donateService.getDiscount(simulatorPlayer);
        if (discount == 0) return false;

        TagData discountTag = new TagData()
                .setEmoji("-" + (int) (discount * 100) + "%")
                .setText("\uE109 Скидка")
                .setTooltip("Скидка");

        if (donateObject instanceof DonateItemData donateItemData) {
            donateItemData.setDiscount(discount);
            donateItemData.getTags().add(discountTag);
            return true;
        }

        return false;
    }

    @Override
    public boolean customize(Player player, DonateObject donateObject) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        boolean customized = false;

        if (customizeDiscount(simulatorPlayer, donateObject)) {
            customized = true;
        }

        return customized;
    }

}
