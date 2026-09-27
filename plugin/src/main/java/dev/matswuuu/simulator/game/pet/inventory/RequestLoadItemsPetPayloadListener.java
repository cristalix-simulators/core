package dev.matswuuu.simulator.game.pet.inventory;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.game.pet.PetService;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.inventory.InventoryMenu;
import dev.matswuuu.simulator.player.inventory.RequestLoadItemsPayload;
import dev.matswuuu.simulator.util.LazyLoadingUtils;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.List;

public class RequestLoadItemsPetPayloadListener
        implements PayloadListener<RequestLoadItemsPayload> {

    private final PetService petService;
    private final InventoryMenu inventoryMenu;

    public RequestLoadItemsPetPayloadListener(PetService petService,
                                              InventoryMenu inventoryMenu) {
        this.petService = petService;
        this.inventoryMenu = inventoryMenu;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:inv-items-req";
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull RequestLoadItemsPayload payload) {
        if (!"pet".equals(payload.getPageId())) return;

        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        int maxSelected = petService.getMaxActivePets(simulatorPlayer);
        inventoryMenu.loadItems(
                simulatorPlayer,
                payload.getPageId(),
                maxSelected,
                payload.getOffset(),
                payload.getSortSettings()
        );
    }

}
