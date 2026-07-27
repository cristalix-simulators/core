package dev.matswuuu.simulator.game.pet.inventory;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.game.pet.PetPlayer;
import dev.matswuuu.simulator.game.pet.PetService;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.inventory.RequestLoadItemsPayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.List;

public class RequestLoadItemsPetPayloadListener
        implements PayloadListener<RequestLoadItemsPayload> {

    private static final int BATCH_SIZE = 100;

    private final PetService petService;
    private final MessageService messageService;

    public RequestLoadItemsPetPayloadListener(PetService petService,
                                              MessageService messageService) {
        this.petService = petService;
        this.messageService = messageService;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:inv-items-req";
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull RequestLoadItemsPayload payload) {
        if (!"pet".equals(payload.getPageId())) return;

        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        List<Pet> pets = simulatorPlayer.getPets();
        payload.setMaxSelected(petService.getMaxActivePets(simulatorPlayer));
        payload.setCount(pets.size());
        payload.setItems(pets.subList(Math.max(0, payload.getOffset() - 1), Math.min(pets.size(), payload.getOffset() + BATCH_SIZE)));
        messageService.send(player, "sim:inv-items-res", payload);
    }

}
