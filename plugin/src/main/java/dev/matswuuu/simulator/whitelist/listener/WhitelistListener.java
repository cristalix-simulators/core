package dev.matswuuu.simulator.whitelist.listener;

import dev.matswuuu.simulator.whitelist.WhitelistService;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.event.Listener;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.EventBus;
import ru.cristalix.core.event.AccountEvent;
import ru.cristalix.core.permissions.IPermissionService;

import java.util.UUID;

@Slf4j
public class WhitelistListener implements Listener {

    public WhitelistListener(WhitelistService whitelistService,
                             IPermissionService permissionService,
                             EventBus<Class<?>> bus) {
        bus.register(this, AccountEvent.Load.class, (event, _) -> {
            if (event.isCancelled()) {
                return;
            }

            UUID playerId = event.getUuid();
            permissionService.getPermissionContext(playerId)
                    .thenAccept(context -> {
                        if (!whitelistService.isAllowed(context)) {
                            event.setCancelled(true);
                            event.setCancelReason("Вход недоступен");
                        }
                    })
                    .exceptionally(e -> {
                        log.error("Failed to check whitelist state. playerId={}", playerId, e);
                        event.setCancelled(true);
                        event.setCancelReason("Не удалось проверить состояние белого списка");
                        return null;
                    });
        }, 101);
    }

}
