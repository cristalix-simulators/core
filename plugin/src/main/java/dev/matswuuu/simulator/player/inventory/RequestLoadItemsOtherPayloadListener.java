package dev.matswuuu.simulator.player.inventory;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

public class RequestLoadItemsOtherPayloadListener implements PayloadListener<RequestLoadItemsPayload> {

    private final InventoryMenu inventoryMenu;

    public RequestLoadItemsOtherPayloadListener(InventoryMenu inventoryMenu) {
        this.inventoryMenu = inventoryMenu;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:inv-items-req";
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull RequestLoadItemsPayload payload) {
        String pageId = payload.getPageId();
        if (!"other".equals(pageId)) return;
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        inventoryMenu.loadItems(simulatorPlayer, payload.getPageId(), -1, payload.getOffset(), payload.getSortSettings());
    }

}
