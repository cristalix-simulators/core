package dev.matswuuu.simulator.whitelist;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.whitelist.config.WhitelistConfig;
import ru.cristalix.core.permissions.IPermissionContext;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;

public class WhitelistService {

    private final ConfigSupplier<WhitelistConfig> whitelistConfig;

    public WhitelistService(ConfigSupplier<WhitelistConfig> whitelistConfig) {
        this.whitelistConfig = whitelistConfig;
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

        Set<String> permissions = permissionContext.getPermissions();
        if (!Collections.disjoint(permissions, config.getWhitelistedPermissions())) {
            return true;
        }
        if (!Collections.disjoint(permissions, config.getBlacklistedPermissions())) {
            return false;
        }

        return config.getWhitelistedPlayers().isEmpty()
                && config.getWhitelistedPermissions().isEmpty();
    }

}
