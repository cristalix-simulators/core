package dev.matswuuu.simulator.game.pet.inventory;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.game.pet.PetService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.inventory.DeleteItemsUpdatePayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class PetDeleteItemsListener implements PayloadListener<DeleteItemsUpdatePayload> {

    private final PetService petService;

    public PetDeleteItemsListener(PetService petService) {
        this.petService = petService;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:inv-delete";
    }

    @Override
    public @NotNull Class<DeleteItemsUpdatePayload> getPayloadType() {
        return DeleteItemsUpdatePayload.class;
    }

    @Override
    public void onMessage(@NotNull Player player, @NotNull DeleteItemsUpdatePayload payload) {
        if (!"pet".equals(payload.getPageId())) return;

        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        petService.deletePets(simulatorPlayer, payload.getItemIds());
    }

}
