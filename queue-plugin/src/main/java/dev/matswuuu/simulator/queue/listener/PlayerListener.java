package dev.matswuuu.simulator.queue.listener;

import dev.matswuuu.simulator.queue.QueueData;
import dev.matswuuu.simulator.queue.QueueService;
import dev.matswuuu.simulator.queue.QueueTitleService;
import dev.matswuuu.simulator.util.PlayerUtils;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.PacketPlayOutPlayerInfo;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import ru.cristalix.core.event.permission.PermissionContextLoadedEvent;
import ru.cristalix.core.permissions.IPermissionService;

import java.util.Map;
import java.util.UUID;

@Slf4j
public class PlayerListener implements Listener {

    private static final String QUEUE_WORLD_NAME = "end";

    private final Plugin plugin;
    private final QueueService queueService;
    private final QueueTitleService titleService;
    private final IPermissionService permissionService;

    public PlayerListener(Plugin plugin,
                          QueueService queueService,
                          QueueTitleService titleService,
                          IPermissionService permissionService) {
        this.plugin = plugin;
        this.queueService = queueService;
        this.titleService = titleService;
        this.permissionService = permissionService;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        setupState(player);
        hideFromOthers(player);
        teleportToSpawn(player);
        enqueue(player);
        titleService.apply(player);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        queueService.removeFromQueue(event.getPlayer());
    }

    private void setupState(Player player) {
        player.setGameMode(GameMode.SPECTATOR);
        player.setAllowFlight(true);
        player.setFlying(true);
        player.setCollidable(false);
        player.setFlySpeed(0);
    }

    private void hideFromOthers(Player player) {
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other.equals(player)) {
                continue;
            }
            hidePreservingTab(player, other);
            hidePreservingTab(other, player);
        }
    }

    private void hidePreservingTab(Player viewer, Player target) {
        viewer.hidePlayer(plugin, target);
        PlayerUtils.send(viewer, new PacketPlayOutPlayerInfo(
                PacketPlayOutPlayerInfo.EnumPlayerInfoAction.ADD_PLAYER,
                PlayerUtils.getPlayer(target)));
    }

    private void teleportToSpawn(Player player) {
        World world = Bukkit.getWorld(QUEUE_WORLD_NAME);
        if (world == null) {
            return;
        }
        player.teleport(world.getSpawnLocation());
    }

    private void enqueue(Player player) {
        UUID playerId = player.getUniqueId();
        permissionService.getPermissionContext(playerId)
                .thenAccept(context -> {
                    if (!player.isOnline()) return;

                    int priority = context.getBestGroup().getPriority();
                    Map<String, String> transferProperties = PlayerUtils.getProfileProperties(player);
                    queueService.addToQueue(new QueueData(playerId, priority, transferProperties));
                })
                .exceptionally(e -> {
                    log.error("Failed to enqueue player. playerId={}", playerId, e);
                    return null;
                });
    }

}
