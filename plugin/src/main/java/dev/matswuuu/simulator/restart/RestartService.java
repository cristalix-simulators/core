package dev.matswuuu.simulator.restart;

import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.util.PlayerUtils;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import ru.cristalix.core.network.Capability;
import ru.cristalix.core.network.ISocketClient;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.realm.RealmId;
import ru.cristalix.core.realm.RealmStatus;
import ru.cristalix.core.transfer.ITransferService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
public class RestartService {

    private static final long SHUTDOWN_GRACE_TICKS = 60L * 20L;

    private final IRealmService realmService;
    private final ITransferService transferService;
    private final SimulatorWorldService worldService;
    private final Plugin plugin;

    @Getter
    private volatile RestartStatePayload state;
    private volatile boolean executed;

    public RestartService(ISocketClient socketClient,
                          IRealmService realmService,
                          ITransferService transferService,
                          SimulatorWorldService worldService,
                          Plugin plugin) {
        this.realmService = realmService;
        this.transferService = transferService;
        this.worldService = worldService;
        this.plugin = plugin;

        socketClient.registerCapabilities(
                Capability.builder()
                        .className(RestartStatePayload.class.getName())
                        .namespace(SimulatorPlugin.NAMESPACE)
                        .notification(true)
                        .build()
        );
        socketClient.addListener(RestartStatePayload.class, (realmId, response) ->
                MinecraftServer.SERVER.postToMainThread(() ->
                        handleState(realmId, response)
                )
        );
    }

    public boolean isScheduled() {
        RestartStatePayload currentState = state;
        return currentState != null && currentState.isScheduled()
                && currentState.getRestartTimeMillis() > System.currentTimeMillis();
    }

    public long getUntilRestart() {
        RestartStatePayload currentState = state;
        if (currentState == null || !currentState.isScheduled()) {
            return -1;
        }
        return currentState.getRestartTimeMillis() - System.currentTimeMillis();
    }

    public void tick() {
        RestartStatePayload currentState = state;
        if (currentState == null || !currentState.isScheduled()
                || executed || System.currentTimeMillis() < currentState.getRestartTimeMillis()) {
            return;
        }
        executed = true;
        executeRestart(currentState);
    }

    private void handleState(RealmId realmId, RestartStatePayload payload) {
        this.state = payload;
        this.executed = false;
        RealmStatus currentStatus = realmService.getCurrentRealmInfo().getStatus();
        if (payload.isScheduled()) {
            if (currentStatus != RealmStatus.RESTARTING) {
                realmService.getCurrentRealmInfo().setStatus(RealmStatus.RESTARTING);
            }
        } else if (currentStatus == RealmStatus.RESTARTING) {
            realmService.getCurrentRealmInfo().setStatus(RealmStatus.WAITING_FOR_PLAYERS);
        }
        log.info("Received restart state: {}", payload);
    }

    private void executeRestart(RestartStatePayload payload) {
        RealmId queueRealm = payload.getQueueRealm();
        log.warn("Network restart initiated. Transferring all players to queue {}", queueRealm);

        List<? extends Player> players = List.copyOf(Bukkit.getOnlinePlayers());
        List<UUID> ids = new ArrayList<>(players.size());
        Map<UUID, Map<String, String>> playerMetadata = new HashMap<>();
        for (Player player : players) {
            Map<String, String> metadata = new HashMap<>(PlayerUtils.getProfileProperties(player));
            locationMetadata(player).ifPresent(location -> metadata.put(RestartConstants.LOCATION, location));
            playerMetadata.put(player.getUniqueId(), metadata);
            ids.add(player.getUniqueId());
        }

        transferService.transferBatch(ids, queueRealm, Map.of(), playerMetadata);
        Bukkit.getScheduler().runTaskLater(plugin, Bukkit::shutdown, SHUTDOWN_GRACE_TICKS);
    }

    private Optional<String> locationMetadata(Player player) {
        Location location = player.getLocation();
        return worldService.getWorld(location.getWorld())
                .map(SimulatorWorld::getId)
                .map(worldId -> worldId + ";"
                        + location.getX() + ";"
                        + location.getY() + ";"
                        + location.getZ() + ";"
                        + location.getYaw() + ";"
                        + location.getPitch());
    }

}
