package dev.matswuuu.simulator.game.pet.listener;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.inventory.SelectableItemUpdatePayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.Collections;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public abstract class PetSelectableItemUpdateListener<T extends SimulatorPlayer>
        implements PayloadListener<SelectableItemUpdatePayload> {

    @Override
    public @NotNull String getChannel() {
        return "sim:inv-upd-item";
    }

    @Override
    public @NotNull Class<SelectableItemUpdatePayload> getPayloadType() {
        return SelectableItemUpdatePayload.class;
    }

    public void register(MessageService messageService) {
        messageService.registerListener(this);
    }

    @Override
    public void onMessage(@NotNull Player player, @NotNull SelectableItemUpdatePayload payload) {
        T simulatorPlayer = getSimulatorPlayer(player);
        if (simulatorPlayer == null || payload.getItemId() == null) {
            return;
        }

        findPet(simulatorPlayer, payload.getItemId())
                .ifPresent(pet -> updatePet(simulatorPlayer, pet, payload));
    }

    @SuppressWarnings("unchecked")
    private T getSimulatorPlayer(Player player) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        Class<T> playerType = getPlayerType();
        if (!playerType.isInstance(simulatorPlayer)) {
            return null;
        }
        return (T) simulatorPlayer;
    }

    private Optional<Pet> findPet(T simulatorPlayer, UUID petId) {
        Collection<Pet> pets = getPets(simulatorPlayer);
        if (pets == null) {
            pets = Collections.emptyList();
        }

        return pets.stream()
                .filter(pet -> Objects.equals(pet.getId(), petId))
                .findFirst();
    }

    protected abstract Class<T> getPlayerType();

    protected abstract Collection<Pet> getPets(T simulatorPlayer);

    protected abstract void updatePet(T simulatorPlayer,
                                      Pet pet,
                                      SelectableItemUpdatePayload payload);

}
