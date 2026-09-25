package dev.matswuuu.simulator.player.inventory;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.LazyLoadingUtils;
import ru.cristalix.core.permissions.IPermissionService;
import ru.cristalix.core.tab.ITabService;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public class InventoryMenu {

    private static final int BATCH_SIZE = 50;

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

    public void loadItems(SimulatorPlayer simulatorPlayer,
                          String section,
                          int maxSelected,
                          int offset,
                          InventorySortSettings sortSettings) {
        Set<String> hidden = inventoryConfig.get().getHiddenObjects();
        List<GameObject> items = simulatorPlayer.getInventory().getItems(section).stream()
                .filter(item -> !hidden.contains(item.getName()))
                .toList();

        List<GameObject> sorted = InventorySortingService.sort(items, sortSettings, section);

        var payload = new RequestLoadItemsPayload();
        payload.setPlayerId(simulatorPlayer.getId());
        payload.setPageId(section);
        payload.setOffset(offset);
        payload.setSortSettings(sortSettings);
        payload.setMaxSelected(maxSelected);
        payload.setCount(sorted.size());
        payload.setItems(LazyLoadingUtils.getBatch(sorted, BATCH_SIZE, offset));
        messageService.send(simulatorPlayer.getPlayer(), "sim:inv-items-res", payload);
    }

}
