package dev.matswuuu.simulator.event;

import com.google.gson.JsonObject;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.event.RetrieveUngivenEventRewardPayload.EventPlacement;
import dev.matswuuu.simulator.event.config.EventConfig;
import dev.matswuuu.simulator.event.config.EventProperties;
import dev.matswuuu.simulator.menu.exception.MenuException;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.JoinEventRequirement;
import dev.matswuuu.simulator.requirement.listener.RequirementListener;
import dev.matswuuu.simulator.guide.GuideRequirementContext;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.zone.WorldZone;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.alert.data.ItemTitle;
import gg.cristalix.wada.component.worldtext.IWorldTextManager;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import ru.cristalix.core.GlobalSerializers;
import ru.cristalix.core.multiarena.ArenaStatus;
import ru.cristalix.core.network.Capability;
import ru.cristalix.core.network.ISocketClient;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

@Slf4j
public class EventService {

    private static final String TEXT_METADATA = "event-text";
    private static final String PORTAL_ZONE = "event-portal";
    public static final int TEXT_SWITCH_INTERVAL_TICKS = 60;

    private final Map<String, EventPlayerMetadataProvider<?>> playerMetadataProviders = new HashMap<>();
    private final Map<UUID, WorldZone> portalZones = new HashMap<>();
    private final Set<UUID> portalPlayers = new HashSet<>();
    private int ticksUntilTextSwitch;
    private int textIndex;

    private final ISocketClient socketClient;
    private final ObjectMapper objectMapper;
    private final SimulatorWorldService worldService;
    private final ConfigSupplier<EventConfig> eventConfig;
    private final RequirementService requirementService;
    private final Map<String, EventData> activeEvents = new ConcurrentHashMap<>();

    public EventService(ISocketClient socketClient,
                        ObjectMapper objectMapper,
                        SimulatorWorldService worldService,
                        ConfigSupplier<EventConfig> eventConfig,
                        RequirementService requirementService) {
        this.socketClient = socketClient;
        this.objectMapper = objectMapper;
        this.worldService = worldService;
        this.eventConfig = eventConfig;
        this.requirementService = requirementService;
        init(eventConfig.get());
    }

    private void init(EventConfig eventConfig) {
        socketClient.registerCapabilities(
                Capability.builder()
                        .className(EventStartPayload.class.getName())
                        .namespace(SimulatorPlugin.NAMESPACE)
                        .notification(true)
                        .build()
        );
        socketClient.registerCapabilities(
                Capability.builder()
                        .className(EventEndPayload.class.getName())
                        .namespace(SimulatorPlugin.NAMESPACE)
                        .notification(true)
                        .build()
        );
        socketClient.registerCapabilities(
                Capability.builder()
                        .className(ManualStartPayload.class.getName())
                        .namespace(SimulatorPlugin.NAMESPACE)
                        .notification(true)
                        .build()
        );

        socketClient.addListener(EventStartPayload.class, (_, payload) -> {
            String eventId = payload.getEventId();
            getEventProperties(eventId).ifPresentOrElse(
                props -> {
                    activeEvents.put(eventId, new EventData(props));
                    announceEventStart(props);
                    log.info("Event registration opened. eventId={}", eventId);
                },
                () -> log.warn("Received start for unknown event. eventId={}", eventId)
            );
        });
        socketClient.addListener(EventEndPayload.class, (_, payload) -> {
            String eventId = payload.getEventId();
            if (activeEvents.remove(eventId) == null) {
                log.warn("Received end for inactive event. eventId={}", eventId);
                return;
            }
            log.info("Event registration closed. eventId={}", eventId);
        });

        for (SimulatorWorld world : worldService.getWorlds()) {
            BaseWorld map = world.getMap();
            map.getZone(PORTAL_ZONE)
                    .ifPresent(zone -> portalZones.put(map.getWorld().getUID(), zone));
        }
    }

    public void checkPortalIntersection(EventMenu eventMenu) {
        Set<UUID> portalPlayers = new HashSet<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            Location location = player.getLocation();
            UUID worldId = location.getWorld().getUID();
            WorldZone worldZone = portalZones.get(worldId);

            if (worldZone != null && worldZone.contains(location)) {
                UUID playerId = simulatorPlayer.getId();
                portalPlayers.add(playerId);
                if (!this.portalPlayers.contains(playerId)) {
                    this.portalPlayers.add(playerId);
                    eventMenu.open(simulatorPlayer);
                }
            }
        }

        this.portalPlayers.retainAll(portalPlayers);
    }

    public void updateTexts() {
        if (ticksUntilTextSwitch-- > 0) {
            return;
        }
        ticksUntilTextSwitch = TEXT_SWITCH_INTERVAL_TICKS - 1;
        String text;
        List<String> texts = buildTexts();
        if (texts.isEmpty()) {
            text = "";
        } else {
            text = texts.get(textIndex % texts.size());
            textIndex = (textIndex + 1) % texts.size();
        }

        IWorldTextManager worldTextManager = Wada.get().getWorldTextManager();
        worldTextManager.getWorldTextsById().values().stream()
                .filter(worldText -> worldText.getBoolean(TEXT_METADATA))
                .forEach(worldText -> worldTextManager.setText(worldText, text));
    }

    private List<String> buildTexts() {
        List<EventData> active = activeEvents.values().stream()
                .sorted(Comparator.comparing(event -> event.getProperties().getId()))
                .toList();
        if (!active.isEmpty()) {
            return active.stream().map(this::buildActiveText).toList();
        }
        return getNextEvent().map(this::buildNextEventText).stream().toList();
    }

    private String buildActiveText(EventData eventData) {
        EventProperties eventProperties = eventData.getProperties();
        int waiting = eventData.getOnline(ArenaStatus.WAITING_PLAYERS);
        int playing = eventData.getOnline(ArenaStatus.STARTED);
        return "§e%s\n§rОжидают §a%s\n§rОнлайн §a%s".formatted(
                eventProperties.getDisplayName(), waiting, playing);
    }

    private String buildNextEventText(EventProperties eventProperties) {
        long timeLeft = Duration.between(LocalTime.now(), eventProperties.getNextTime()).toSeconds();
        long hours = timeLeft / 3600;
        long minutes = (timeLeft % 3600) / 60;
        long seconds = timeLeft % 60;
        return "§e%s\nДо начала: §a%02d:%02d:%02d".formatted(
                eventProperties.getDisplayName(), hours, minutes, seconds);
    }

    public void registerMetadataProvider(String arenaType,
                                         EventPlayerMetadataProvider<?> provider) {
        playerMetadataProviders.put(arenaType, provider);
    }

    public Optional<EventPlayerMetadataProvider<?>> getMetadataProvider(String arenaType) {
        return Optional.ofNullable(playerMetadataProviders.get(arenaType));
    }

    public Optional<EventProperties> getEventProperties(String eventId) {
        return eventConfig.get().getEvents().stream()
                .filter(event -> event.getId().equals(eventId))
                .findFirst();
    }

    public EventProperties requireEventProperties(String eventId) {
        return getEventProperties(eventId)
                .orElseThrow(() -> new IllegalStateException("Event not found: %s".formatted(eventId)));
    }

    public Set<String> getEventIds() {
        return eventConfig.get().getEvents().stream()
                .map(EventProperties::getId)
                .collect(Collectors.toSet());
    }

    public Optional<EventData> getActiveEvent(String eventId) {
        return Optional.ofNullable(activeEvents.get(eventId));
    }

    public Collection<EventData> getActiveEvents() {
        return Collections.unmodifiableCollection(activeEvents.values());
    }

    public Optional<EventProperties> getNextEvent() {
        int now = LocalTime.now().toSecondOfDay();
        EventProperties found = null;
        int minDiff = Integer.MAX_VALUE;
        for (EventProperties event : eventConfig.get().getEvents()) {
            for (LocalTime time : event.getTime()) {
                int diff = (time.toSecondOfDay() - now + 86400) % 86400;
                if (diff < minDiff) {
                    minDiff = diff;
                    found = event;
                }
            }
        }
        return Optional.ofNullable(found);
    }

    public void startEvent(EventProperties eventProperties) {
        activeEvents.put(eventProperties.getId(), new EventData(eventProperties));
        announceEventStart(eventProperties);
    }

    private void announceEventStart(EventProperties eventProperties) {
        ItemTitle itemTitle = ItemTitle.builder()
                .itemStack(eventProperties.getTitleItemStack().getItemStack())
                .title("§e" + eventProperties.getDisplayName())
                .subTitle("§aВперед к порталу!")
                .build();
        Wada.get().getAlertManager().sendItemTitle(itemTitle, Bukkit.getOnlinePlayers());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public CompletableFuture<Void> register(SimulatorPlayer simulatorPlayer, String eventId) {
        EventData eventData = activeEvents.get(eventId);
        if (eventData == null) {
            CompletableFuture<Void> failed = new CompletableFuture<>();
            failed.completeExceptionally(new MenuException("§cРегистрация на событие закрыта"));
            return failed;
        }
        EventProperties eventProperties = requireEventProperties(eventId);
        // Claimed before the write so a repeat click can never be credited twice.
        boolean firstRegistration = eventData.registerOnce(simulatorPlayer.getId());
        EventSettings eventSettings = EventSettings.builder()
                .type(eventId)
                .minPlayers(eventProperties.getMinPlayers())
                .maxPlayers(eventProperties.getMaxPlayers())
                .metadata(new JsonObject())
                .build();
        JsonObject playerMetadata = getMetadataProvider(eventId)
                .map(provider -> ((EventPlayerMetadataProvider) provider).getMetadata(simulatorPlayer))
                .map(objectMapper::writeValueAsString)
                .map(json -> GlobalSerializers.fromJson(json, JsonObject.class))
                .orElse(new JsonObject());

        Map<UUID, JsonObject> players = Map.of(simulatorPlayer.getId(), playerMetadata);
        var payload = new PlayersJoinEventPayload(eventSettings, players);
        socketClient.write(SimulatorPlugin.NAMESPACE, payload);
        if (firstRegistration) {
            requirementService.callListeners(
                    simulatorPlayer,
                    JoinEventRequirement.class,
                    new RequirementListener.Context(Map.of(
                            JoinEventRequirement.EVENT_ID, eventId)
                    )
            );
        }

        log.info("Send event queue join payload. players={}, firstRegistration={}",
                players, firstRegistration);
        return CompletableFuture.completedFuture(null);
    }

    public void givePoints(SimulatorPlayer simulatorPlayer) {
        UUID playerId = simulatorPlayer.getId();
        var payload = new RetrieveUngivenEventRewardPayload(playerId);
        socketClient.<RetrieveUngivenEventRewardPayload>writeAndAwaitResponse(SimulatorPlugin.NAMESPACE, payload)
                .whenCompleteAsync((response, ex) -> {
                    if (ex != null) {
                        if (ex instanceof TimeoutException) {
                            log.warn("Event service is unavailable, skipping ungiven rewards. playerId={}", playerId);
                        } else {
                            log.error("Failed to retrieve ungiven event rewards. playerId={}", playerId, ex);
                        }
                        return;
                    }

                    List<EventPlacement> placements = response.getPlacements();
                    if (placements == null || placements.isEmpty()) {
                        log.info("Player has no pending event rewards. playerId={}", playerId);
                        return;
                    }

                    Player player = simulatorPlayer.getPlayer();
                    if (!player.isOnline()) {
                        log.warn("Player left during retrieving ungiven event rewards. playerId={}", playerId);
                        // Placements were already taken from the storage, so they have to be saved again
                        savePlacements(playerId, placements);
                        return;
                    }

                    double points = resolvePoints(placements);
                    if (points > 0) {
                        simulatorPlayer.addResource("event-points", points);
                        log.info("Gave event points. playerId={}, points={}, placements={}", playerId, points, placements);
                    } else {
                        log.info("Event rewards resolved to no points. playerId={}, placements={}", playerId, placements);
                    }
                }, MinecraftServer.SERVER::postToMainThread);
    }

    private double resolvePoints(List<EventPlacement> placements) {
        double points = 0;
        for (EventPlacement placement : placements) {
            EventProperties properties = getEventProperties(placement.eventId()).orElse(null);
            if (properties == null) {
                log.warn("Unknown event in pending reward, skipping. eventId={}, place={}",
                        placement.eventId(), placement.place());
                continue;
            }

            points += properties.getParticipationPointsReward() + properties.getPointsReward(placement.place());
        }
        return points;
    }

    private void savePlacements(UUID playerId, List<EventPlacement> placements) {
        placements.forEach(placement -> socketClient.write(
                SimulatorPlugin.NAMESPACE,
                new SaveEventRewardPayload(placement.eventId(), Map.of(playerId, placement.place()))
        ));
        log.info("Restored ungiven event rewards. playerId={}, placements={}", playerId, placements);
    }

}
