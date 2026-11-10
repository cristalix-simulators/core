package dev.matswuuu.simulator.permission;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import ru.cristalix.core.event.permission.PermissionContextLoadedEvent;
import ru.cristalix.core.permissions.IPermissionContext;
import ru.cristalix.core.tab.ITabService;

public class PermissionListener implements Listener {

    private final PermissionService permissionService;
    private final Plugin plugin;
    private final ITabService tabService;

    public PermissionListener(PermissionService permissionService) {
        this(permissionService, null, null);
    }

    public PermissionListener(PermissionService permissionService, Plugin plugin, ITabService tabService) {
        this.permissionService = permissionService;
        this.plugin = plugin;
        this.tabService = tabService;
    }

    @EventHandler
    public void onPermissionContextLoaded(PermissionContextLoadedEvent event) {
        IPermissionContext context = event.getContext();
        permissionService.loadPermissions(context);

        // The core swaps this context in for an online player only after the event returns.
        Bukkit.getScheduler().runTask(plugin, () -> {
            Player player = Bukkit.getPlayer(context.getId());
            if (player != null) {
                tabService.update(player);
            }
        });
    }

}
