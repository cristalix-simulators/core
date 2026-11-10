package dev.matswuuu.simulator.permission;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.permission.config.PermissionConfig;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import ru.cristalix.core.permissions.IGroup;
import ru.cristalix.core.permissions.IPermissionContext;
import ru.cristalix.core.permissions.IPermissionService;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;

@Slf4j
public class PermissionService {

    private final IPermissionService permissionService;
    private final ConfigSupplier<PermissionConfig> permissionConfig;

    public PermissionService(IPermissionService permissionService,
                             ConfigSupplier<PermissionConfig> permissionConfig) {
        this.permissionService = permissionService;
        this.permissionConfig = permissionConfig;

        permissionConfig.onReload(this::destroy, this::init);
    }

    private void init(PermissionConfig config) {
        config.getCustomGroups().forEach(permissionService::registerGroup);
    }

    private void destroy(PermissionConfig config) {
        config.getCustomGroups().forEach(group -> permissionService.removeGroup(group.getName()));
    }

    public void loadPermissions(IPermissionContext context) {
        PermissionConfig config = permissionConfig.get();
        UUID playerId = context.getId();

        String groupName = config.getPlayerGroups().get(playerId);
        if (groupName != null) {
            IGroup group = permissionService.getGroup(groupName);
            if (group == null) {
                log.error("Invalid group: {}", groupName);
            } else {
                context.registerGroup(group);
            }
        }

        Set<String> permissions = config.getPermissions().getOrDefault(playerId, Collections.emptySet());
        context.addPermissions(permissions);

        context.addPermissions(config.getGlobalPermissions());
    }

}
