package dev.matswuuu.simulator.player;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.config.PlayerConfig;
import lombok.extern.slf4j.Slf4j;

import java.util.Collection;
import java.util.HashMap;
import java.util.UUID;

@Slf4j
public abstract class SimulatorPlayerService<T extends SimulatorPlayer> {

    private final ConfigSupplier<PlayerConfig> playerConfig;

    public SimulatorPlayerService(ConfigSupplier<PlayerConfig> playerConfig) {
        this.playerConfig = playerConfig;
    }

    public void initializeInventory(SimulatorPlayerInventory playerInventory) {
        PlayerConfig config = playerConfig.get();
        playerInventory.setLimits(new HashMap<>(config.getInventoryBaseLimits()));
        playerInventory.setDefaultItemLimit(config.getDefaultItemLimit());
    }

    public boolean addItem(T simulatorPlayer, GameObject item) {
        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        if (inventory.addItem(item) == SimulatorPlayerInventory.AddResult.LIMIT_REACHED) {
            NotificationService.send(simulatorPlayer, "§cНе осталось свободного места в инвентаре");
            return false;
        }

        return true;
    }

    public void removeItem(T simulatorPlayer, GameObject item) {
        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        inventory.removeItem(item);
    }

    public void removeItems(T simulatorPlayer, Collection<UUID> ids) {
        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        for (UUID itemId : ids) {
            inventory.getItem(itemId).ifPresent(inventory::removeItem);
        }
    }


//    public boolean addAlien(SimulatorPlayer simulatorPlayer, Alien alien) {
//        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
//        if (inventory.addAlien(alien) == SimulatorPlayerInventory.AddResult.LIMIT_REACHED) {
//            return false;
//            // TODO: Send error message
//        }
//
//        return true;
//    }
//
//    public void deleteAliens(AlienSimulatorPlayer simulatorPlayer,
//                             Collection<UUID> alienIds) {
//        simulatorPlayer.getInventory().getAliens().removeIf(alien -> alienIds.contains(alien.getId()));
//        log.info("Deleted aliens. playerId={}, alienIds={}", simulatorPlayer.getId(), alienIds);
//    }

}