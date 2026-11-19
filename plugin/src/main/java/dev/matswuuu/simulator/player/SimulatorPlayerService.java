package dev.matswuuu.simulator.player;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.config.PlayerConfig;
import dev.matswuuu.simulator.player.donate.CargoModuleDonateProcessor;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Slf4j
public abstract class SimulatorPlayerService<T extends SimulatorPlayer> {

    private final DonateService donateService;
    private final ConfigSupplier<PlayerConfig> playerConfig;

    public SimulatorPlayerService(DonateService donateService,
                                  ConfigSupplier<PlayerConfig> playerConfig) {
        this.donateService = donateService;
        this.playerConfig = playerConfig;
    }

    public void initializeBaseStats(SimulatorPlayer simulatorPlayer) {
        PlayerConfig config = playerConfig.get();
        Player player = simulatorPlayer.getPlayer();
        player.getAttribute(Attribute.GENERIC_MAX_HEALTH).setBaseValue(config.getMaxHealth());
        player.setHealth(config.getMaxHealth());
        player.setFoodLevel(20);
    }

    public void initializeInventory(SimulatorPlayer simulatorPlayer) {
        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();

        PlayerConfig config = playerConfig.get();
        inventory.setLimits(new HashMap<>(config.getInventoryBaseLimits()));
        inventory.setDefaultItemLimit(config.getDefaultItemLimit());
        inventory.setUnlimitedItems(new HashSet<>(config.getUnlimitedItems()));
        inventory.setUnlimitedItemTypes(new HashSet<>(config.getUnlimitedItemTypes()));

        if (simulatorPlayer.hasPerk(CargoModuleDonateProcessor.ID)) {
            Map<String, Integer> limits = inventory.getLimits();
            config.getCargoModuleLimits()
                    .forEach((key, value) -> limits.merge(key, value, Integer::sum));
        }

        log.info("Initialized player inventory. playerId={}, limits={}",
                simulatorPlayer.getId(), inventory.getLimits());
    }

    public boolean addItem(T simulatorPlayer, GameObject item) {
        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        if (inventory.addItem(item) == SimulatorPlayerInventory.AddResult.LIMIT_REACHED) {
            NotificationService.send(simulatorPlayer, SimulatorI18n.COMMON_INVENTORY_FULL);
            return false;
        }

        if (item instanceof GameResource resource) {
            simulatorPlayer.notifyResourceChanged(resource.getName());
        }
        return true;
    }

    public void takeItem(T simulatorPlayer, GameObject item) {
        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        inventory.removeItem(item);
        if (item instanceof GameResource resource) {
            simulatorPlayer.notifyResourceChanged(resource.getName());
        }
    }

    public <I extends GameObject & CountableItem> void takeItem(T simulatorPlayer,
                                                                I item,
                                                                BigNumber quantity) {
        BigNumber newQuantity = item.getQuantity().subtract(quantity);
        // Resources stay in the inventory at zero instead of being removed
        if (item instanceof GameResource resource) {
            item.setQuantity(newQuantity.atLeast(BigNumber.ZERO));
            simulatorPlayer.notifyResourceChanged(resource.getName());
        } else if (newQuantity.greaterThanOrEqual(1)) {
            item.setQuantity(newQuantity);
        } else {
            takeItem(simulatorPlayer, item);
        }
    }

    public void takeItemsByIds(T simulatorPlayer, Collection<UUID> ids) {
        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        for (UUID itemId : ids) {
            inventory.getItem(itemId).ifPresent(inventory::removeItem);
        }
    }

    public CompletableFuture<Map<String, GameResource>> getResources(SimulatorPlayer simulatorPlayer,
                                                                    Collection<String> resourceNames) {
        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        Map<String, GameResource> resources = inventory.getItems(GameResource.class).stream()
                .filter(resource -> resourceNames.contains(resource.getName()))
                .collect(Collectors.toMap(GameResource::getName, resource -> resource));

        if (resourceNames.contains(DonateService.DONATE_KEY)) {
            return donateService.getBalance(simulatorPlayer)
                    .thenApply(balanceData -> {
                        int crystals = balanceData.getCrystals();
                        int bonuses = balanceData.getCoins();
                        resources.get(DonateService.DONATE_KEY).setValue(new BigNumber(crystals + bonuses));
                        return resources;
                    });
        } else {
            return CompletableFuture.completedFuture(resources);
        }
    }

    public boolean hasEnoughItems(SimulatorPlayer simulatorPlayer,
                                  Map<String, ? extends Number> items) {
        for (var e : items.entrySet()) {
            String resourceName = e.getKey();
            double count = e.getValue().doubleValue();
            GameResource playerResource = simulatorPlayer.requireResource(resourceName);
            if (playerResource.getValue().lessThan(count)) return false;
        }
        return true;
    }

    public boolean hasEnoughItems(SimulatorPlayer simulatorPlayer,
                                  Collection<GameResource> items) {
        for (GameResource resource : items) {
            String resourceName = resource.getName();
            BigNumber count = resource.getValue();
            GameResource playerResource = simulatorPlayer.requireResource(resourceName);
            if (playerResource.getValue().lessThan(count)) return false;
        }

        return true;
    }

    public void addItems(SimulatorPlayer simulatorPlayer,
                          Map<String, ? extends Number> items) {
        for (var e : items.entrySet()) {
            String resourceName = e.getKey();
            double count = e.getValue().doubleValue();
            simulatorPlayer.addResource(resourceName, count);
        }
    }

    public void addItems(SimulatorPlayer simulatorPlayer,
                          Collection<GameResource> items) {
        for (GameResource resource : items) {
            String resourceName = resource.getName();
            BigNumber count = resource.getValue();
            simulatorPlayer.addResource(resourceName, count);
        }
    }

    public void takeItems(SimulatorPlayer simulatorPlayer,
                          Map<String, ? extends Number> items) {
        for (var e : items.entrySet()) {
            String resourceName = e.getKey();
            double count = e.getValue().doubleValue();
            simulatorPlayer.addResource(resourceName, -count);
        }
    }

    public void takeItems(SimulatorPlayer simulatorPlayer,
                          Collection<GameResource> items) {
        for (GameResource resource : items) {
            String resourceName = resource.getName();
            BigNumber count = resource.getValue();
            simulatorPlayer.subtractResource(resourceName, count);
        }
    }

}
