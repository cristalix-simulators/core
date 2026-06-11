package dev.matswuuu.simulator.permission;

import dev.matswuuu.config.ConfigSupplier;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import ru.cristalix.core.event.permission.PermissionContextLoadedEvent;
import ru.cristalix.core.permissions.IPermissionContext;
import ru.cristalix.core.permissions.PermissionContext;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;

public class PermissionService {

    private final ConfigSupplier<PermissionConfig> permissionConfig;

    public PermissionService(ConfigSupplier<PermissionConfig> permissionConfig) {
        this.permissionConfig = permissionConfig;
    }

    public void loadPermissions(IPermissionContext context) {
        PermissionConfig config = permissionConfig.get();
        UUID playerId = context.getId();
        Set<String> permissions = config.getPermissions().getOrDefault(playerId, Collections.emptySet());
        context.addPermissions(permissions);
    }

}
