package dev.matswuuu.simulator.player.inventory;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.util.LazyLoadingUtils;
import ru.cristalix.core.permissions.IPermissionService;
import ru.cristalix.core.tab.ITabService;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

public class InventoryMenu {

    private static final int BATCH_SIZE = 75;

    private final IPermissionService permissionService;
    private final ITabService tabService;
    private final MessageService messageService;
    private final ConfigSupplier<InventoryConfig> inventoryConfig;

    public InventoryMenu(IPermissionService permissionService,
                         ITabService tabService,
                         MessageService messageService,
                         ConfigSupplier<InventoryConfig> inventoryConfig) {
        this.permissionService = permissionService;
        this.tabService = tabService;
        this.messageService = messageService;
        this.inventoryConfig = inventoryConfig;
    }

    public void open(SimulatorPlayer simulatorPlayer, UUID playerId) {
        permissionService.getPermissionContext(playerId)
                .thenAccept(context ->
                    tabService.getTabView(playerId).getFormattedComponent(playerId)
                            .thenAccept(component -> {
                                var payload = new OpenPlayerInventoryPayload(
                                        playerId,
                                        component.toLegacyText(),
                                        context.getTextures(),
                                        simulatorPlayer.getPerks()
                                );
                                messageService.send(simulatorPlayer.getPlayer(), "sim:open-inv", payload);
                            })
                );
    }

    public void open(SimulatorPlayer simulatorPlayer) {
        open(simulatorPlayer, simulatorPlayer.getId());
    }

    private String resolveType(Collection<GameObject> items) {
        List<String> types = items.stream()
                .map(item -> GameObject.REGISTRY.getSubtype(item.getClass()))
                .distinct()
                .toList();
        if (types.size() == 1) {
            return types.getFirst();
        } else {
            return null;
        }
    }

    public void loadItems(SimulatorPlayer simulatorPlayer,
                          String section,
                          int maxSelected,
                          int offset,
                          InventorySortSettings sortSettings) {
        loadItems(simulatorPlayer, section, maxSelected, offset, sortSettings, null, item -> true);
    }

    /**
     * Sends one batch of the section's items that match {@code filter}. The batch and the total
     * count come from the filtered list, so the client pages through the filtered items only; the
     * limit still describes the whole section. {@code filterKey} is echoed back as received.
     */
    public void loadItems(SimulatorPlayer simulatorPlayer,
                          String section,
                          int maxSelected,
                          int offset,
                          InventorySortSettings sortSettings,
                          String filterKey,
                          Predicate<GameObject> filter) {
        Set<String> hidden = inventoryConfig.get().getHiddenObjects();
        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        List<GameObject> items = inventory.getItems(section).stream()
                .filter(item -> !hidden.contains(item.getName()))
                .toList();
        List<GameObject> filtered = items.stream()
                .filter(filter)
                .toList();

        List<GameObject> sorted = InventorySortingService.sort(filtered, sortSettings, section, simulatorPlayer);
        // In case when page have only 1 item class
        String objectType = resolveType(items);

        var payload = new RequestLoadItemsPayload();
        payload.setPlayerId(simulatorPlayer.getId());
        payload.setPageId(section);
        payload.setOffset(offset);
        payload.setSortSettings(InventorySortingService.hasSorter(simulatorPlayer) ? sortSettings : null);
        payload.setFilter(filterKey);
        payload.setMaxSelected(maxSelected);
        payload.setLimit(objectType == null || inventory.isUnlimitedType(objectType)
                ? -1
                : inventory.getLimit(objectType));
        payload.setCount(sorted.size());
        payload.setItems(LazyLoadingUtils.getBatch(sorted, BATCH_SIZE, offset));
        messageService.send(simulatorPlayer.getPlayer(), "sim:inv-items-res", payload);
    }

}
