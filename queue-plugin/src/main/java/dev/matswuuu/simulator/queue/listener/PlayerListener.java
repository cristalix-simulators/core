package dev.matswuuu.simulator.queue.listener;

import dev.matswuuu.simulator.queue.QueueData;
import dev.matswuuu.simulator.queue.QueueService;
import dev.matswuuu.simulator.util.PlayerUtils;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import ru.cristalix.core.permissions.IPermissionService;

import java.util.Map;
import java.util.UUID;

public class PlayerListener implements Listener {

    private static final String QUEUE_WORLD_NAME = "end";

    private final Plugin plugin;
    private final QueueService queueService;

    public PlayerListener(Plugin plugin, QueueService queueService) {
        this.plugin = plugin;
        this.queueService = queueService;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        setupState(player);
        hideFromOthers(player);
        teleportToSpawn(player);
        enqueue(player);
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
            player.hidePlayer(plugin, other);
            other.hidePlayer(plugin, player);
        }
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
        IPermissionService.get().getPermissionContext(playerId).thenAccept(context -> {
            int priority = context.getBestGroup().getPriority();
            Map<String, String> transferProperties = PlayerUtils.getProfileProperties(player);
            queueService.addToQueue(player, new QueueData(playerId, priority, transferProperties));
        });
    }

}
