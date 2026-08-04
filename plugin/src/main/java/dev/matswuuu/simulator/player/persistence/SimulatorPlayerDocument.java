package dev.matswuuu.simulator.player.persistence;

import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.game.resource.persistent.GameResourceDocument;
import dev.matswuuu.simulator.lootbox.persistent.PlayerLootBoxStoreDocument;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.persistent.PlayerRebirthStoreDocument;
import dev.matswuuu.simulator.settings.persistence.SimulatorPlayerSettingsDocument;
import lombok.Data;

import java.util.*;
import java.util.stream.Collectors;

@Data
public abstract class SimulatorPlayerDocument<T extends SimulatorPlayer> {

    private UUID id;
    private Map<String, Integer> purchasedDonate = new HashMap<>();
    private Map<String, BigNumber> statistics = new HashMap<>();
    private PlayerLootBoxStoreDocument lootBoxStore;
    private SimulatorPlayerSettingsDocument settings;
    private PlayerRebirthStoreDocument rebirthStore;
    private SimulatorPlayerInventoryDocument inventory;
    private long lastJoinTime;

    protected abstract T createPlayer(UUID playerId);

    public void write(T simulatorPlayer) {
        setId(simulatorPlayer.getId());
        setInventory(SimulatorPlayerInventoryDocument.from(simulatorPlayer.getInventory()));
        setPurchasedDonate(simulatorPlayer.getPurchasedDonate());
        setStatistics(simulatorPlayer.getStatistics());
        setLootBoxStore(PlayerLootBoxStoreDocument.from(simulatorPlayer.getLootBoxStore()));
        setSettings(SimulatorPlayerSettingsDocument.from(simulatorPlayer.getSettings()));
        setRebirthStore(PlayerRebirthStoreDocument.from(simulatorPlayer.getRebirthStore()));
        setLastJoinTime(simulatorPlayer.getLastJoinTime());
    }

    public T read() {
        T simulatorPlayer = createPlayer(id);
        if (inventory != null) {
            simulatorPlayer.setInventory(SimulatorPlayerInventoryDocument.to(simulatorPlayer, inventory));
        }
        simulatorPlayer.setPurchasedDonate(purchasedDonate);
        simulatorPlayer.setStatistics(statistics);
        if (lootBoxStore != null) {
            simulatorPlayer.setLootBoxStore(PlayerLootBoxStoreDocument.to(lootBoxStore));
        }
        if (settings != null) {
            simulatorPlayer.setSettings(SimulatorPlayerSettingsDocument.to(settings));
        }
        if (rebirthStore != null) {
            simulatorPlayer.setRebirthStore(PlayerRebirthStoreDocument.to(rebirthStore));
        }

        simulatorPlayer.getInventory().getItems(Aura.class).stream()
                .filter(Aura::isSelected)
                .findFirst()
                .ifPresent(aura -> simulatorPlayer.setActiveAuraId(aura.getId()));
        Set<UUID> petIds = simulatorPlayer.getInventory().getItems(Pet.class).stream()
                .filter(Pet::isSelected)
                .map(Pet::getId)
                .collect(Collectors.toSet());
        simulatorPlayer.setActivePetIds(petIds);

        simulatorPlayer.setLastJoinTime(lastJoinTime);

        return simulatorPlayer;
    }

}
