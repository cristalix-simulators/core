package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.resource.config.GameResourceDefinition;
import dev.matswuuu.simulator.lootbox.config.LootBoxConfig;
import dev.matswuuu.simulator.lootbox.config.LootBoxDefinition;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.ModelDisplayUtils;
import dev.matswuuu.simulator.util.NumberUtils;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.worldtext.data.WorldText;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.ArmorStand;

public class LootBoxService {

    private final SimulatorWorldService worldService;
    private final GameObjectService gameObjectService;
    private final DonateService donateService;
    private final ConfigSupplier<LootBoxConfig> lootBoxConfig;

    public LootBoxService(SimulatorWorldService worldService,
                          GameObjectService gameObjectService,
                          DonateService donateService,
                          ConfigSupplier<LootBoxConfig> lootBoxConfig) {
        this.worldService = worldService;
        this.gameObjectService = gameObjectService;
        this.donateService = donateService;
        this.lootBoxConfig = lootBoxConfig;

        for (LootBoxDefinition lootBoxDefinition : lootBoxConfig.get().getLootBoxes()) {
            initializeLootBox(lootBoxDefinition);
        }
    }

    private double getDiscount(SimulatorPlayer simulatorPlayer, String currency) {
        if (currency.equals(DonateService.DONATE_KEY)) {
            return donateService.getDiscount(simulatorPlayer);
        } else {
            return 0;
        }
    }

    private String getCurrencyEmoji(String currency) {
        if (currency.equals(DonateService.DONATE_KEY)) {
            return "\uE03A";
        } else {
            GameResourceDefinition definition = gameObjectService.requireDefinition(currency);
            return definition.getEmoji();
        }
    }

    private void initializeLootBox(LootBoxDefinition lootBoxDefinition) {
        Location location = worldService.requireLocation(lootBoxDefinition.getLocation());
        location.getBlock().setType(Material.BARRIER);

        ArmorStand stand = location.getWorld().spawn(location, ArmorStand.class);
        stand.setInvulnerable(true);
        stand.setCanMove(false);
        stand.setCanTick(false);
        stand.setVisible(false);
        stand.setHelmet(lootBoxDefinition.getItemDisplay().getItem());

        WorldText worldText = (WorldText) Wada.get().getWorldObjectManager().findObjectByKey(lootBoxDefinition.getTextKey());
        if (worldText == null) {
            throw new IllegalStateException("No world text found for key: %s".formatted(lootBoxDefinition.getTextKey()));
        }

        LootBox lootBox = new LootBox(lootBoxDefinition, worldText, stand);
        worldText.setTextProvider(player -> {
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            String currency = lootBox.getCurrency();
            String emoji = getCurrencyEmoji(currency);
            double discount = getDiscount(simulatorPlayer, currency);
            BigNumber price = lootBox.getLowestPrice();
            return worldText.getText()
                    .replace("%price%", NumberUtils.formatPrice(emoji, price, discount));
        });
    }

}
