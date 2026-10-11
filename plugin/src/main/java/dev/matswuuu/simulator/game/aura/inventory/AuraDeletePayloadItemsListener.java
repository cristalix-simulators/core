package dev.matswuuu.simulator.game.aura.inventory;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.game.aura.AuraService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.inventory.DeleteItemsUpdatePayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class AuraDeletePayloadItemsListener implements PayloadListener<DeleteItemsUpdatePayload> {

    private final AuraService auraService;

    public AuraDeletePayloadItemsListener(AuraService auraService) {
        this.auraService = auraService;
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
        if (!"aura".equals(payload.getPageId())) return;

        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        auraService.deleteAuras(simulatorPlayer, payload.getItemIds());
    }

}
