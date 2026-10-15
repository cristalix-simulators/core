package dev.matswuuu.simulator.game.pet;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.game.pet.config.PetConfig;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.util.DataWatcherUtils;
import dev.matswuuu.simulator.util.ModelDisplayUtils;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.DataWatcherObject;
import net.minecraft.server.v1_12_R1.DataWatcherRegistry;
import net.minecraft.server.v1_12_R1.NBTTagCompound;
import net.minecraft.server.v1_12_R1.NBTTagList;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
public class PetService {

    private static final DataWatcherObject<NBTTagCompound> PET_DATA_WATCHER =
            new DataWatcherObject<>(101, DataWatcherRegistry.n);

    @SuppressWarnings("rawtypes")
    private final SimulatorPlayerService playerService;
    private final ConfigSupplier<PetConfig> petConfig;

    public PetService(SimulatorPlayerService<?> playerService,
                      ConfigSupplier<PetConfig> petConfig) {
        this.playerService = playerService;
        this.petConfig = petConfig;
    }

    public int getMaxActivePets(SimulatorPlayer simulatorPlayer) {
        int maxActivePets = petConfig.get().getMaxActivePets();
        if (simulatorPlayer.hasPerk("pet-slot-1")) {
            maxActivePets += 1;
        }
        if (simulatorPlayer.hasPerk("pet-slot-2")) {
            maxActivePets += 1;
        }
        return maxActivePets;
    }

    public void setSelected(SimulatorPlayer simulatorPlayer, Pet pet, boolean selected) {
        log.info("setSelected: playerId={}, petId={}, selected={}", simulatorPlayer.getId(), pet.getId(), selected);

        Set<UUID> activePetIds = simulatorPlayer.getActivePetIds();
        UUID petId = pet.getId();

        pet.setSelected(selected);
        if (selected) {
            activePetIds.add(petId);
        } else {
            activePetIds.remove(petId);
        }

        simulatorPlayer.invalidateStatCache();
        updatePets(simulatorPlayer);
    }

    public void setLocked(SimulatorPlayer simulatorPlayer, Pet pet, boolean locked) {
        log.info("setLocked: playerId={}, petId={}, locked={}", simulatorPlayer.getId(), pet.getId(), locked);
        pet.setLocked(locked);
    }

    @SuppressWarnings("unchecked")
    public void deletePets(SimulatorPlayer simulatorPlayer, Collection<UUID> petIds) {
        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        petIds = petIds.stream()
                .map(inventory::<Pet>getItem)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .filter(pet -> !pet.isLocked())
                .map(IdentifiableGameObject::getId)
                .collect(Collectors.toSet());

        playerService.takeItemsByIds(simulatorPlayer, petIds);
        Set<UUID> activePetIds = simulatorPlayer.getActivePetIds();
        if (activePetIds.removeAll(petIds)) {
            simulatorPlayer.invalidateStatCache();
            updatePets(simulatorPlayer);
        }
    }

    public void updatePets(SimulatorPlayer simulatorPlayer) {
        List<Pet> activePets = simulatorPlayer.getActivePets();

        NBTTagCompound nbtTag = new NBTTagCompound();
        NBTTagList petList = new NBTTagList();
        nbtTag.set("pets", petList);

        for (Pet pet : activePets) {
            NBTTagCompound petTag = new NBTTagCompound();
            petTag.setUUID("id", pet.getId());
            petTag.setString("displayName", pet.getDisplayName());
            petTag.set("modelDisplay", ModelDisplayUtils.toNbt(pet.getModelDisplay()));
            petList.add(petTag);
        }

        DataWatcherUtils.update(simulatorPlayer.getPlayer(), PET_DATA_WATCHER, nbtTag);
    }

}
