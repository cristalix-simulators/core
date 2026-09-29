package dev.matswuuu.simulator.whitelist;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.whitelist.config.WhitelistConfig;
import ru.cristalix.core.permissions.IPermissionContext;
import ru.cristalix.core.permissions.IPermissionService;

import java.util.UUID;

public class WhitelistService {

    private final ConfigSupplier<WhitelistConfig> whitelistConfig;
    private final IPermissionService permissionService;

    public WhitelistService(ConfigSupplier<WhitelistConfig> whitelistConfig,
                            IPermissionService permissionService) {
        this.whitelistConfig = whitelistConfig;
        this.permissionService = permissionService;
    }

    public boolean isAllowed(IPermissionContext permissionContext) {
        WhitelistConfig config = whitelistConfig.get();

        UUID playerId = permissionContext.getId();
        if (config.getWhitelistedPlayers().contains(playerId)) {
            return true;
        }
        if (config.getBlacklistedPlayers().contains(playerId)) {
            return false;
        }

        for (String permission : config.getWhitelistedPermissions()) {
            if (!permissionService.hasPermission(playerId, permission)) {
                return true;
            }
        }
        for (String permission : config.getBlacklistedPermissions()) {
            if (!permissionContext.getPermissions().contains(permission)) {
                return false;
            }
        }

        return config.getWhitelistedPlayers().isEmpty()
                && config.getWhitelistedPermissions().isEmpty();
    }

}
