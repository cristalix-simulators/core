package dev.matswuuu.simulator.queue;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.queue.config.QueueConfig;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.realm.RealmId;
import ru.cristalix.core.realm.RealmInfo;
import ru.cristalix.core.realm.RealmStatus;
import ru.cristalix.core.transfer.ITransferService;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.stream.Collectors;

@Slf4j
public class QueueService {

    private static final int INITIAL_CAPACITY = 100;

    private final PriorityBlockingQueue<QueueData> queue = new PriorityBlockingQueue<>(
            INITIAL_CAPACITY, Comparator.comparingInt(QueueData::priority).reversed());
    private final Set<Integer> blockedRealms = ConcurrentHashMap.newKeySet();

    private final IRealmService realmService;
    private final ITransferService transferService;
    private final ConfigSupplier<QueueConfig> queueConfig;

    private volatile boolean queueBlocked;

    public QueueService(IRealmService realmService,
                        ITransferService transferService,
                        ConfigSupplier<QueueConfig> queueConfig) {
        this.realmService = realmService;
        this.transferService = transferService;
        this.queueConfig = queueConfig;
    }

    public void init() {
        realmService.forceUpdate();
    }

    public void tick() {
        if (queueBlocked) {
            return;
        }

        QueueConfig config = queueConfig.get();
        List<RealmInfo> availableRealms = realmService.getRealmsOfType(config.getRealmType()).stream()
                .filter(realmInfo -> realmInfo.getStatus() == RealmStatus.WAITING_FOR_PLAYERS)
                .filter(realmInfo -> config.getGroupName().equals(realmInfo.getGroupName()))
                .filter(realmInfo -> isInBounds(config, realmInfo))
                .filter(realmInfo -> !blockedRealms.contains(realmInfo.getRealmId().getId()))
                .sorted(Comparator.comparingInt(RealmInfo::getCurrentPlayers))
                .collect(Collectors.toList());
        if (availableRealms.isEmpty()) {
            return;
        }

        List<QueueData> players = pollPlayers(config.getLimit(availableRealms.size()));
        if (players.isEmpty()) {
            return;
        }

        log.info("Attempt to split {} players into {} realms", players.size(), availableRealms.size());
        List<QueueData> untransferredPlayers = transfer(players, availableRealms);
        if (!untransferredPlayers.isEmpty()) {
            log.info("Could not transfer {} players. Returning them to queue", untransferredPlayers.size());
        }
        queue.addAll(untransferredPlayers);
    }

    public boolean toggleBlockedRealm(int realmId) {
        if (blockedRealms.remove(realmId)) {
            log.info("Unblocked realm {}", realmId);
            return false;
        }
        blockedRealms.add(realmId);
        log.info("Blocked realm {}", realmId);
        return true;
    }

    public void setQueueBlocked(boolean blocked) {
        this.queueBlocked = blocked;
        log.info("Queue transfers {}", blocked ? "blocked" : "unblocked");
    }

    public void addToQueue(QueueData queueData) {
        queue.add(queueData);
        log.info("Added {} to queue with priority {}, properties {}",
                queueData.playerId(), queueData.priority(), queueData.transferProperties());
    }

    public void removeFromQueue(Player player) {
        UUID playerId = player.getUniqueId();
        queue.removeIf(queueData -> queueData.playerId().equals(playerId));
        log.info("Removed {} from queue", playerId);
    }

    private List<QueueData> pollPlayers(int limit) {
        int size = Math.min(queue.size(), limit);
        List<QueueData> players = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            players.add(queue.poll());
        }
        return players;
    }

    private List<QueueData> transfer(List<QueueData> players, List<RealmInfo> realms) {
        long currentTime = System.currentTimeMillis();

        List<QueueData> untransferredPlayers = new ArrayList<>();
        List<List<QueueData>> chunks = partition(players, realms.size());
        for (int chunkIndex = 0; chunkIndex < chunks.size(); chunkIndex++) {
            RealmId realmId = realms.get(chunkIndex % realms.size()).getRealmId();
            List<QueueData> chunk = new ArrayList<>(chunks.get(chunkIndex));

            Iterator<QueueData> iterator = chunk.iterator();
            while (iterator.hasNext()) {
                QueueData queueData = iterator.next();
                if (queueData.getAllowTime() > currentTime) {
                    untransferredPlayers.add(queueData);
                    iterator.remove();
                    continue;
                }

                RealmId targetRealm = queueData.getTargetRealm();
                if (targetRealm != null) {
                    UUID playerId = queueData.playerId();
                    log.info("Transferring {} to target {}", playerId, targetRealm);
                    transferService.transfer(playerId, targetRealm);
                    iterator.remove();
                }
            }

            List<UUID> ids = new ArrayList<>(chunk.size());
            Map<UUID, Map<String, String>> playerMetadata = new HashMap<>();
            for (QueueData queueData : chunk) {
                ids.add(queueData.playerId());
                playerMetadata.put(queueData.playerId(), queueData.transferProperties());
            }

            log.info("Transferring {} players to {}", ids.size(), realmId);
            transferService.transferBatch(ids, realmId, Map.of(QueueConstants.QUEUE_KEY, "true"), playerMetadata);
        }

        return untransferredPlayers;
    }

    private boolean isInBounds(QueueConfig config, RealmInfo realmInfo) {
        int id = realmInfo.getRealmId().getId();
        List<Integer> bounds = config.getBounds();
        if (bounds.isEmpty()) {
            return true;
        }
        if (bounds.size() == 2) {
            return id >= bounds.getFirst() && id <= bounds.getLast();
        }
        return bounds.contains(id);
    }

    private static List<List<QueueData>> partition(List<QueueData> players, int size) {
        List<List<QueueData>> partitions = new ArrayList<>();
        for (int i = 0; i < players.size(); i += size) {
            partitions.add(players.subList(i, Math.min(i + size, players.size())));
        }
        return partitions;
    }

}
