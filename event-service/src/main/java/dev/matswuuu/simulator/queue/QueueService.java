package dev.matswuuu.simulator.queue;

import dev.matswuuu.simulator.base.BaseServiceApp;

import com.google.gson.JsonObject;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.event.EventSettings;
import dev.matswuuu.simulator.event.PlayersJoinEventPayload;
import dev.matswuuu.simulator.schedule.EventConfig;
import dev.matswuuu.simulator.schedule.EventProperties;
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
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
public class QueueService {

    private static final String ARENA_ID = "arenaId";
    private static final String EVENT_ID = "eventId";
    private static final String BACK_REALM = "backRealmId";
    private static final long TOWER_REQUEST_TIMEOUT_SECONDS = 15;
    /** Share of the event duration that must still be left for an existing arena to accept queued players. */
    private static final double MIN_TIME_LEFT_RATIO = 0.8;

    private final Map<UUID, QueuedEventData> events = new ConcurrentHashMap<>();
    private final Map<String, QueuedEventData> queues = new ConcurrentHashMap<>();
    private final ISocketClient socketClient;
    private final IRealmService realmService;
    private final IMultiArenaService arenaService;
    private final ITransferService transferService;
    private final ConfigSupplier<EventConfig> eventConfig;

    public QueueService(ISocketClient socketClient,
                        IRealmService realmService,
                        IMultiArenaService arenaService,
                        ITransferService transferService,
                        ConfigSupplier<EventConfig> eventConfig) {
        this.socketClient = socketClient;
        this.realmService = realmService;
        this.arenaService = arenaService;
        this.transferService = transferService;
        this.eventConfig = eventConfig;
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
            log.info("Received event queue join payload. sourceRealmId={}, payload={}", realmId, payload);
            try {
                EventSettings settings = payload.getSettings();
                Map<UUID, JsonObject> players = payload.getPlayers();
                processPlayers(settings, realmId, players);
            } catch (Throwable t) {
                log.error("Failed to handle event queue join payload. sourceRealmId={}, payload={}",
                        realmId, payload, t);
            }
        });
    }

    public void processPlayers(EventSettings settings,
                               RealmId sourceRealmId,
                               Map<UUID, JsonObject> players) {
        RealmId backRealm = getBackRealm(sourceRealmId);
        log.info("Resolved back realm. sourceRealmId={}, backRealm={}", sourceRealmId, backRealm);
        for (JsonObject data : players.values()) {
            data.addProperty(BACK_REALM, backRealm.getRealmName());
        }

        tryMovePlayers(settings, players)
                .whenComplete((moved, ex) -> {
                    try {
                        if (ex != null) {
                            log.error("Failed to move players. eventType={}, players={}",
                                    settings.getType(), players.keySet(), ex);
                        }
                        if (ex != null || !moved) {
                            addPlayers(settings, players);
                        }
                    } catch (Throwable t) {
                        log.error("Failed to add players to event queue. eventType={}, players={}",
                                settings.getType(), players.keySet(), t);
                    }
                });
    }

    private void addPlayers(EventSettings eventSettings, Map<UUID, JsonObject> players) {
        QueuedEventData eventData = queues.computeIfAbsent(
                eventSettings.getType(), _ -> new QueuedEventData(eventSettings));

        log.info("Added player to event queue. eventSettings={}, players={}", eventSettings, players);

        Map<UUID, JsonObject> leftover = eventData.addPlayers(players);
        if (eventData.canStart()) {
            startArena(eventData);
        } else {
            log.info("Event queue cannot start yet. eventType={}, state={}, queuedPlayers={}, minPlayers={}",
                    eventSettings.getType(), eventData.getState(), eventData.getPlayers().size(),
                    eventSettings.getMinPlayers());
        }
        if (!leftover.isEmpty()) {
            queues.remove(eventSettings.getType(), eventData);
            addPlayers(eventSettings, leftover);
        }
    }

    private void startArena(QueuedEventData eventData) {
        EventSettings eventSettings = eventData.getSettings();
        eventData.setState(QueuedEventState.INITIALIZING);
        eventData.setStartTime(System.currentTimeMillis());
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
        log.info("Requesting event arena. arenaInfo={}, players={}", arenaInfo, eventData.getPlayers().keySet());
        arenaService.createArenaRequest(arenaInfo, eventData.getPlayers().keySet())
                .orTimeout(TOWER_REQUEST_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .whenComplete((realmId, ex) -> {
                    if (ex != null) {
                        log.error("Failed to create event arena. eventData={}", eventData, ex);
                        eventData.setState(QueuedEventState.WAITING_FOR_PLAYERS);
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
        String arenaName = EventSettings.getArenaName(BaseServiceApp.PROFILE);
        log.info("Requesting event arenas. arenaName={}, eventType={}", arenaName, settings.getType());
        return arenaService.getArenas(arenaName)
                .orTimeout(TOWER_REQUEST_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .thenApply(arenas -> {
                    log.info("Received event arenas. arenaName={}, count={}, arenas={}",
                            arenaName, arenas.size(), arenas);
                    clearEvents(arenas);

                    for (ArenaData arena : arenas) {
                        if (arena.getStatus() == ArenaStatus.TERMINATING) continue;
                        if (arena.getCurrentPlayers() + players.size() > arena.getInfo().getMaxPlayers()) continue;

                        ArenaInfo arenaInfo = arena.getInfo();
                        if (!arenaInfo.getType().equalsIgnoreCase(settings.getType())) continue;

                        JsonObject arenaSettings = arenaInfo.getSettings();
                        if (!arenaSettings.has(EVENT_ID)) continue;

                        UUID eventId = UUID.fromString(arenaSettings.get(EVENT_ID).getAsString());
                        QueuedEventData eventData = events.get(eventId);
                        if (eventData == null) continue;

                        double timeLeftRatio = getTimeLeftRatio(eventData);
                        if (timeLeftRatio <= MIN_TIME_LEFT_RATIO) {
                            log.info("Skipped event arena with too little time left. arenaId={}, eventId={}, timeLeftRatio={}",
                                    arena.getId(), eventId, timeLeftRatio);
                            continue;
                        }

                        movePlayers(arena, eventData, players);
                        return true;
                    }

                    return false;
                });
    }

    /**
     * Share of the event duration still left since its arena was requested in {@link #startArena}.
     * Returns {@code 0} when the arena was never requested or the event is not configured.
     */
    private double getTimeLeftRatio(QueuedEventData eventData) {
        long startTime = eventData.getStartTime();
        if (startTime <= 0) {
            return 0;
        }

        String eventType = eventData.getSettings().getType();
        Optional<EventProperties> properties = eventConfig.get().getEvents().stream()
                .filter(event -> event.getId().equalsIgnoreCase(eventType))
                .findFirst();
        if (properties.isEmpty()) {
            log.warn("Event is not configured, cannot compute time left. eventType={}", eventType);
            return 0;
        }

        long duration = properties.get().getDuration().toMillis();
        long timeLeft = duration - (System.currentTimeMillis() - startTime);
        return Math.clamp((double) timeLeft / duration, 0, 1);
    }

    private void movePlayers(ArenaData arenaData,
                             QueuedEventData eventData,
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
