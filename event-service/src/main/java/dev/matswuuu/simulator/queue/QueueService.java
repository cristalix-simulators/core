package dev.matswuuu.simulator.queue;

import dev.matswuuu.simulator.base.BaseServiceApp;

import com.google.gson.JsonObject;
import dev.matswuuu.simulator.event.EventData;
import dev.matswuuu.simulator.event.EventSettings;
import dev.matswuuu.simulator.event.EventState;
import dev.matswuuu.simulator.event.PlayersJoinEventPayload;
import lombok.extern.slf4j.Slf4j;
import ru.cristalix.core.multiarena.*;
import ru.cristalix.core.network.Capability;
import ru.cristalix.core.network.ISocketClient;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.realm.RealmId;
import ru.cristalix.core.realm.RealmInfo;
import ru.cristalix.core.transfer.ITransferService;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
public class QueueService {

    private static final String ARENA_ID = "arenaId";
    private static final String EVENT_ID = "eventId";
    private static final String BACK_REALM = "backRealmId";

    private final Map<UUID, EventData> events = new ConcurrentHashMap<>();
    private final Map<String, EventData> queues = new ConcurrentHashMap<>();
    private final ISocketClient socketClient;
    private final IRealmService realmService;
    private final IMultiArenaService arenaService;
    private final ITransferService transferService;

    public QueueService(ISocketClient socketClient,
                        IRealmService realmService,
                        IMultiArenaService arenaService,
                        ITransferService transferService) {
        this.socketClient = socketClient;
        this.realmService = realmService;
        this.arenaService = arenaService;
        this.transferService = transferService;
        init();
    }

    public void init() {
        socketClient.registerCapabilities(
                Capability.builder()
                        .className(PlayersJoinEventPayload.class.getName())
                        .namespace(BaseServiceApp.NAMESPACE)
                        .notification(true)
                        .build()
        );
        socketClient.addListener(PlayersJoinEventPayload.class, (realmId, payload) -> {
            EventSettings settings = payload.getSettings();
            Map<UUID, JsonObject> players = payload.getPlayers();
            processPlayers(settings, realmId, players);
        });
    }

    public void processPlayers(EventSettings settings,
                               RealmId sourceRealmId,
                               Map<UUID, JsonObject> players) {
        RealmId backRealm = getBackRealm(sourceRealmId);
        for (JsonObject data : players.values()) {
            data.addProperty(BACK_REALM, backRealm.getRealmName());
        }

        tryMovePlayers(settings, players)
                .whenComplete((moved, ex) -> {
                    if (ex != null) {
                        log.error("Failed to move players", ex);
                    }
                    if (ex != null || !moved) {
                        addPlayers(settings, players);
                    }
                });
    }

    private void addPlayers(EventSettings eventSettings, Map<UUID, JsonObject> players) {
        EventData eventData = queues.computeIfAbsent(
                eventSettings.getType(), _ -> new EventData(eventSettings));

        log.info("Added player to event queue. eventSettings={}, players={}", eventSettings, players);

        Map<UUID, JsonObject> leftover = eventData.addPlayers(players);
        if (eventData.canStart()) {
            startArena(eventData);
        }
        if (!leftover.isEmpty()) {
            queues.remove(eventSettings.getType(), eventData);
            addPlayers(eventSettings, leftover);
        }
    }

    private void startArena(EventData eventData) {
        EventSettings eventSettings = eventData.getSettings();
        eventData.setState(EventState.INITIALIZING);
        events.put(eventData.getId(), eventData);

        JsonObject playersMetadata = new JsonObject();
        eventData.getPlayers().forEach((playerId, data) -> playersMetadata.add(playerId.toString(), data));

        JsonObject settings = eventSettings.getMetadata();
        settings.addProperty(EVENT_ID, eventData.getId().toString());
        settings.add("playersMetadata", playersMetadata);

        ArenaInfo arenaInfo = ArenaInfo.builder()
                .name(EventSettings.getArenaName(BaseServiceApp.PROFILE))
                .type(eventSettings.getType())
                .minPlayers(eventSettings.getMinPlayers())
                .maxPlayers(eventSettings.getMaxPlayers())
                .settings(settings)
                .build();
        arenaService.createArenaRequest(arenaInfo, eventData.getPlayers().keySet())
                .whenComplete((realmId, ex) -> {
                    if (ex != null) {
                        log.error("Failed to create event arena. eventData={}", eventData, ex);
                        eventData.setState(EventState.WAITING_FOR_PLAYERS);
                        queues.putIfAbsent(eventSettings.getType(), eventData);
                        return;
                    }
                    queues.remove(eventSettings.getType(), eventData);
                    log.info("Created event arena. eventData={}, realmId={}", eventData, realmId);
                });
    }

    private void clearEvents(Collection<ArenaData> arenas) {
        Set<UUID> activeEvents = new HashSet<>();
        for (ArenaData arena : arenas) {
            ArenaInfo arenaInfo = arena.getInfo();
            JsonObject settings = arenaInfo.getSettings();
            if (!settings.has(EVENT_ID)) continue;

            UUID eventId = UUID.fromString(settings.get(EVENT_ID).getAsString());
            activeEvents.add(eventId);
        }
        events.keySet().retainAll(activeEvents);
    }

    private CompletableFuture<Boolean> tryMovePlayers(EventSettings settings,
                                                      Map<UUID, JsonObject> players) {
        return arenaService.getArenas(EventSettings.getArenaName(BaseServiceApp.PROFILE))
                .thenApply(arenas -> {
                    clearEvents(arenas);

                    for (ArenaData arena : arenas) {
                        if (arena.getStatus() != ArenaStatus.WAITING_PLAYERS) continue;
                        if (arena.getCurrentPlayers() + players.size() > arena.getInfo().getMaxPlayers()) continue;

                        ArenaInfo arenaInfo = arena.getInfo();
                        if (!arenaInfo.getType().equalsIgnoreCase(settings.getType())) continue;

                        JsonObject arenaSettings = arenaInfo.getSettings();
                        if (!arenaSettings.has(EVENT_ID)) continue;

                        UUID eventId = UUID.fromString(arenaSettings.get(EVENT_ID).getAsString());
                        EventData eventData = events.get(eventId);
                        if (eventData == null) continue;

                        movePlayers(arena, eventData, players);
                        return true;
                    }

                    return false;
                });
    }

    private void movePlayers(ArenaData arenaData,
                             EventData eventData,
                             Map<UUID, JsonObject> players) {
        // No leftover is expected because we filter arena by free slots
        eventData.addPlayers(players);

        Map<UUID, Map<String, String>> playerMetadata = new HashMap<>();
        players.forEach((playerId, data) -> {
            playerMetadata.put(playerId, data.asMap().entrySet().stream()
                    .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().toString())));
        });

        transferService.transferBatch(
                players.keySet(),
                arenaData.getRealmId(),
                Map.of(ARENA_ID, arenaData.getId().toString()),
                playerMetadata
        );
        log.info("Moved players to existing arena. arenaId={}, players={}", arenaData.getId(), players);
    }

    private RealmId getBackRealm(RealmId sourceRealmId) {
        RealmInfo realmInfo = realmService.getRealmById(sourceRealmId);
        if (realmInfo == null) {
            return sourceRealmId;
        }

        RealmId lobby = realmInfo.getLobbyFallback();
        if (lobby == null) {
            return sourceRealmId;
        }

        if (realmService.getRealmById(lobby) != null) {
            return lobby;
        }

        return sourceRealmId;
    }

}
