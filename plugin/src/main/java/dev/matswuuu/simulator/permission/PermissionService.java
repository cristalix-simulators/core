package dev.matswuuu.simulator.permission;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.permission.config.PermissionConfig;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import ru.cristalix.core.permissions.IGroup;
import ru.cristalix.core.permissions.IPermissionContext;
import ru.cristalix.core.permissions.IPermissionService;

import java.util.Collections;
import java.util.Objects;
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
            config.getCustomGroups().stream()
                    .filter(group -> group.getName().equals(groupName))
                    .findFirst()
                    .ifPresentOrElse(
                            group -> applyGroup(context, group),
                            () -> log.error("Invalid group. groupName={}, playerId={}", groupName, playerId)
                    );
        }

        Set<String> permissions = config.getPermissions().getOrDefault(playerId, Collections.emptySet());
        context.addPermissions(permissions);
        context.addPermissions(config.getGlobalPermissions());
    }

    /**
     * Assigns a configured group and makes it the one displayed. Registering alone is not enough:
     * the context only displays the highest priority role, and the player's Cristalix custom profile
     * overrides group prefixes in tab and display names.
     */
    private void applyGroup(IPermissionContext context, IGroup group) {
        IGroup previousDisplayGroup = context.getDisplayGroup();
        String previousColor = context.getColor();

        context.registerGroup(group);
        context.setDisplayGroup(group);

        if (previousDisplayGroup == null || Objects.equals(previousColor, previousDisplayGroup.getNameColor())) {
            context.setColor(group.getNameColor());
        }

        if (group instanceof CustomGroup customGroup) {
            context.setCustomProfile(customGroup.toProfile(context.getCustomProfile()));
        }

        log.info("Registered group. groupName={}, playerId={}", group.getName(), context.getId());
    }

}
