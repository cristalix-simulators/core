package dev.matswuuu.simulator.player.inventory;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import ru.cristalix.core.permissions.IPermissionService;
import ru.cristalix.core.tab.ITabService;

import java.util.UUID;

public class InventoryMenu {

    private final IPermissionService permissionService;
    private final ITabService tabService;
    private final MessageService messageService;

    public InventoryMenu(IPermissionService permissionService,
                         ITabService tabService,
                         MessageService messageService) {
        this.permissionService = permissionService;
        this.tabService = tabService;
        this.messageService = messageService;
    }

    public void open(SimulatorPlayer simulatorPlayer, UUID playerId) {
        permissionService.getPermissionContext(playerId)
                .thenAccept(context ->
                    tabService.getTabView(playerId).getFormattedComponent(playerId)
                            .thenAccept(component -> {
                                var payload = new OpenPlayerInventoryPayload(
                                        playerId,
                                        component.toLegacyText(),
                                        context.getTextures()
                                );
                                messageService.send(simulatorPlayer.getPlayer(), "sim:open-inv", payload);
                            })
                );
    }

    public void open(SimulatorPlayer simulatorPlayer) {
        open(simulatorPlayer, simulatorPlayer.getId());
    }

}
