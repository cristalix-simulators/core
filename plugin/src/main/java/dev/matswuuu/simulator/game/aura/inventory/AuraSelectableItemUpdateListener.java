package dev.matswuuu.simulator.game.aura.inventory;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.game.aura.AuraPlayer;
import dev.matswuuu.simulator.game.aura.AuraService;
import dev.matswuuu.simulator.player.inventory.SelectableItemUpdatePayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class AuraSelectableItemUpdateListener
        implements PayloadListener<SelectableItemUpdatePayload> {

    private final AuraService auraService;

    public AuraSelectableItemUpdateListener(AuraService auraService) {
        this.auraService = auraService;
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
        if (!"aura".equals(payload.getPageId())) return;

        AuraPlayer auraPlayer = player.getBungeePlayer();
        UUID auraId = payload.getItemId();
        Aura aura = auraPlayer.getAura(auraId)
                .orElseThrow(() -> new RuntimeException("Aura not found: " + auraId));
        boolean selected = payload.isSelected();
        boolean locked = payload.isLocked();

        auraPlayer.getActiveAura().ifPresent(currentAura -> auraService.setSelected(auraPlayer, currentAura, false));
        if (selected) {
            auraService.setSelected(auraPlayer, aura, true);
        }
        if (aura.isLocked() != locked) {
            auraService.setLocked(auraPlayer, aura, locked);
        }
    }

}
