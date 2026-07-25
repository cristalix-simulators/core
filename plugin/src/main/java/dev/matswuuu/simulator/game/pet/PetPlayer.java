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

    Optional<Pet> getActivePet();

}
