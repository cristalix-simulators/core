package dev.matswuuu.simulator.donate.customizer;

import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.wada.menu.donate.DonateObjectCustomizer;
import dev.matswuuu.wada.menu.donate.data.DonateObject;
import dev.matswuuu.wada.menu.donate.data.TagData;
import dev.matswuuu.wada.menu.donate.data.item.DonateItemData;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.Set;

public class SimulatorDonateCustomizer implements DonateObjectCustomizer {

    private final Set<DonateObjectCustomizer> customizers = new HashSet<>();

    public SimulatorDonateCustomizer() {

    }

    public void addCustomizer(DonateObjectCustomizer customizer) {
        customizers.add(customizer);
    }

    @Override
    public boolean customize(Player player, DonateObject donateObject) {
        boolean customized = false;

        for (DonateObjectCustomizer customizer : customizers) {
            if (customizer.customize(player, donateObject)) {
                customized = true;
            }
        }

        return customized;
    }

}
