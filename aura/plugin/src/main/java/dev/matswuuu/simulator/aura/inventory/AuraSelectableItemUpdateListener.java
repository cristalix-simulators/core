package dev.matswuuu.simulator.aura.inventory;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.aura.AuraPlayer;
import dev.matswuuu.simulator.aura.AuraService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.inventory.SelectableItemUpdatePayload;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.aura.IAuraManager;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.Collections;
import java.util.Objects;
import java.util.Optional;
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
        AuraPlayer auraPlayer = player.getBungeePlayer();
        UUID auraId = payload.getItemId();
        Aura aura = auraPlayer.getAura(auraId)
                .orElseThrow(() -> new RuntimeException("Aura not found: " + auraId));
        boolean selected = payload.isSelected();
        boolean locked = payload.isLocked();

//        if (aura.isSelected() != selected) {
//            auraService.setSelected(auraPlayer, aura, selected);
//        }
        if (aura.isLocked() != locked) {
            auraService.setLocked(auraPlayer, aura, locked);
        }
    }

}
