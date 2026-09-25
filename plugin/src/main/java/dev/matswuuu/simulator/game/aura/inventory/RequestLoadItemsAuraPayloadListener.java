package dev.matswuuu.simulator.game.aura.inventory;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.game.aura.AuraPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.inventory.InventoryMenu;
import dev.matswuuu.simulator.player.inventory.RequestLoadItemsPayload;
import dev.matswuuu.simulator.util.LazyLoadingUtils;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.List;

public class RequestLoadItemsAuraPayloadListener
        implements PayloadListener<RequestLoadItemsPayload> {

    private final InventoryMenu inventoryMenu;

    public RequestLoadItemsAuraPayloadListener(InventoryMenu inventoryMenu) {
        this.inventoryMenu = inventoryMenu;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:inv-items-req";
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull RequestLoadItemsPayload payload) {
        if (!"aura".equals(payload.getPageId())) return;
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        inventoryMenu.loadItems(simulatorPlayer, payload.getPageId(), 1, payload.getOffset(), payload.getSortSettings());
    }

}
