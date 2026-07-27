package dev.matswuuu.simulator.game.pet.inventory;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.game.pet.PetPlayer;
import dev.matswuuu.simulator.game.pet.PetService;
import dev.matswuuu.simulator.game.pet.config.PetConfig;
import dev.matswuuu.simulator.menu.MenuService;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.inventory.SelectableItemUpdatePayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class PetSelectableItemUpdateListener
        implements PayloadListener<SelectableItemUpdatePayload> {

    private final PetService petService;

    public PetSelectableItemUpdateListener(PetService petService) {
        this.petService = petService;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:inv-upd-item";
    }

    @Override
    public @NotNull Class<SelectableItemUpdatePayload> getPayloadType() {
        return SelectableItemUpdatePayload.class;
    }

    @Override
    public void onMessage(@NotNull Player player, @NotNull SelectableItemUpdatePayload payload) {
        if (!"pet".equals(payload.getPageId())) return;

        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        UUID petId = payload.getItemId();
        Pet pet = simulatorPlayer.getPet(petId)
                .orElseThrow(() -> new IllegalStateException("Pet not found: " + petId));
        boolean selected = payload.isSelected();
        boolean locked = payload.isLocked();

        if (selected && !simulatorPlayer.isPetActive(petId)) {
            if (simulatorPlayer.getActivePets().size() + 1 >= petService.getMaxActivePets(simulatorPlayer)) {
                throw new IllegalStateException("Max pets selected");
            }

            petService.setSelected(simulatorPlayer, pet, true);
        } else if (!selected && simulatorPlayer.isPetActive(petId)) {
            petService.setSelected(simulatorPlayer, pet, false);
        }

        if (pet.isLocked() != locked) {
            petService.setLocked(simulatorPlayer, pet, locked);
        }
    }

}
