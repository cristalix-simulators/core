package dev.matswuuu.simulator.game.pet;

import dev.matswuuu.simulator.pet.Pet;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PetPlayer {

    Player getPlayer();

    List<Pet> getPets();

    default Optional<Pet> getPet(UUID id) {
        return getPets().stream()
                .filter(pet -> pet.getId().equals(id))
                .findFirst();
    }

    List<Pet> getActivePets();

    default boolean isPetActive(UUID id) {
        return getActivePets().stream()
                .anyMatch(pet -> pet.getId().equals(id));
    }

}
