package dev.matswuuu.simulator.visual.donate;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.wada.WadaAddons;
import dev.matswuuu.wada.menu.donate.IDonateMenuModule;
import org.bukkit.Location;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class DonateButtonManager {

    private final Map<UUID, DonateButton> buttons = new HashMap<>();
    private final VisualObjectService visualObjectService;
    private final SimulatorWorldService worldService;
    private final DonateService donateService;

    public DonateButtonManager(VisualObjectService visualObjectService,
                               SimulatorWorldService worldService,
                               DonateService donateService,
                               ConfigSupplier<DonateButtonConfig> donateButtonConfig) {
        this.visualObjectService = visualObjectService;
        this.worldService = worldService;
        this.donateService = donateService;
        init(donateButtonConfig.get());
        donateButtonConfig.onReload(this::clean, this::init);
    }

    private void init(DonateButtonConfig donateButtonConfig) {
        for (DonateButtonDefinition button : donateButtonConfig.getButtons()) {
            Location location = worldService.requireLocation(button.getLocation());
            DonateButton donateButton = new DonateButton(location);
            donateButton.setLocationAndRotation(location);
            donateButton.setPrice(button.getPrice());
            donateButton.setSize(button.getSize());
            donateButton.setDiscountProvider(donateService::getDiscount);
            donateButton.<SimulatorPlayer>setPurchaseStateProvider(simulatorPlayer ->
                    donateService.isLimitReached(simulatorPlayer, button.getDonateItemKey()));
            donateButton.setOnClick(simulatorPlayer -> {
                IDonateMenuModule donateMenu = WadaAddons.get().getMenuManager().getDonateMenu();
                donateMenu.openItem(button.getDonateItemKey(), simulatorPlayer.getPlayer());
            });
            donateButton.setKey(button.getKey());
            visualObjectService.addVisualObjects(donateButton);
            buttons.put(donateButton.getId(), donateButton);
        }
    }

    private void clean(DonateButtonConfig config) {
        visualObjectService.removeVisualObjects(buttons.values());
        buttons.clear();
    }

    public Optional<DonateButton> getButton(UUID buttonId) {
        return Optional.ofNullable(buttons.get(buttonId));
    }

    public void updateButtons(SimulatorPlayer simulatorPlayer) {
        visualObjectService.updateViewers(simulatorPlayer, buttons.values());
    }

}
