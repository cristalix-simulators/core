package dev.matswuuu.simulator.game.pet.inventory;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.game.pet.PetPlayer;
import dev.matswuuu.simulator.game.pet.PetService;
import dev.matswuuu.simulator.game.pet.config.PetConfig;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.player.inventory.SelectableItemUpdatePayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class PetSelectableItemUpdateListener
        implements PayloadListener<SelectableItemUpdatePayload> {

    private final PetService petService;
    private final ConfigSupplier<PetConfig> petConfig;

    public PetSelectableItemUpdateListener(PetService petService,
                                           ConfigSupplier<PetConfig> petConfig) {
        this.petService = petService;
        this.petConfig = petConfig;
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
        PetPlayer petPlayer = player.getBungeePlayer();
        UUID petId = payload.getItemId();
        Pet pet = petPlayer.getPet(petId)
                .orElseThrow(() -> new RuntimeException("Pet not found: " + petId));
        boolean selected = payload.isSelected();
        boolean locked = payload.isLocked();

        if (selected && !petPlayer.isPetActive(petId)) {
            int maxActive = petConfig.get().getMaxActivePets();
            if (petPlayer.getActivePets().size() >= maxActive) {
                return;
            }
            petService.setSelected(petPlayer, pet, true);
        } else if (!selected && petPlayer.isPetActive(petId)) {
            petService.setSelected(petPlayer, pet, false);
        }
        if (pet.isLocked() != locked) {
            petService.setLocked(petPlayer, pet, locked);
        }
    }

}
