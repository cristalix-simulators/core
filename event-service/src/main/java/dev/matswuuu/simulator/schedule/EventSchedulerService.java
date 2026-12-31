package dev.matswuuu.simulator.schedule;

import dev.matswuuu.simulator.base.BaseServiceApp;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.bot.SendBotNotificationPayload;
import dev.matswuuu.simulator.event.EventEndPayload;
import dev.matswuuu.simulator.event.EventStartPayload;
import dev.matswuuu.simulator.event.ManualStartPayload;
import lombok.extern.slf4j.Slf4j;
import ru.cristalix.core.network.Capability;
import ru.cristalix.core.network.ISocketClient;

import java.time.Instant;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
public class EventSchedulerService {

    private final ISocketClient socketClient;
    private final ConfigSupplier<EventConfig> scheduleConfig;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    private final Set<String> activeEventIds = ConcurrentHashMap.newKeySet();
    /**
     * Registration end time of manually started events. A manual start opens registration for the
     * configured duration regardless of the schedule, so the periodic check must not close it early.
     */
    private final Map<String, Instant> manualRegistrationEnds = new ConcurrentHashMap<>();

    public EventSchedulerService(ISocketClient socketClient,
                                 ConfigSupplier<EventConfig> scheduleConfig) {
        this.socketClient = socketClient;
        this.scheduleConfig = scheduleConfig;
    }

    public void init() {
        socketClient.registerCapabilities(
                Capability.builder()
                        .className(ManualStartPayload.class.getName())
                        .namespace(BaseServiceApp.NAMESPACE)
                        .notification(false)
                        .build()
        );
        socketClient.addListener(ManualStartPayload.class, (realmId, payload) -> {
            handleManualStart(payload);
            socketClient.forward(realmId, payload);
        });

        scheduler.scheduleAtFixedRate(() -> {
            try {
                checkEventStart();
            } catch (Exception e) {
                log.error("Failed to check events start", e);
            }
        }, 0, 1, TimeUnit.MINUTES);
    }

    public void destroy() {
        scheduler.shutdownNow();
    }

    private synchronized void checkEventStart() {
        Instant now = Instant.now();
        manualRegistrationEnds.values().removeIf(end -> !now.isBefore(end));

        Set<String> openEventIds = scheduleConfig.get().getEvents().stream()
                .filter(schedule -> isRegistrationOpen(schedule) || manualRegistrationEnds.containsKey(schedule.getId()))
                .map(EventProperties::getId)
                .collect(Collectors.toSet());

        for (String activeEventId : new HashSet<>(activeEventIds)) {
            if (!openEventIds.contains(activeEventId)) {
                activeEventIds.remove(activeEventId);
                manualRegistrationEnds.remove(activeEventId);
                writeEnd(activeEventId);
            }
        }

        for (String openEventId : openEventIds) {
            if (activeEventIds.add(openEventId)) {
                writeStart(openEventId);
            }
        }
    }

    private boolean isRegistrationOpen(EventProperties schedule) {
        long durationSeconds = schedule.getDuration().getSeconds();
        int nowSecond = LocalTime.now().toSecondOfDay();
        return schedule.getTimes().stream()
                .anyMatch(time -> (nowSecond - time.toSecondOfDay() + 86400) % 86400 < durationSeconds);
    }

    private synchronized void handleManualStart(ManualStartPayload payload) {
        String eventId = payload.getEventId();
        EventProperties properties = scheduleConfig.get().getEvents().stream()
                .filter(schedule -> schedule.getId().equals(eventId))
                .findFirst()
                .orElse(null);
        if (properties == null) {
            log.warn("Manual start failed: event not found in schedule. eventId={}", eventId);
            payload.setResponseMessage("Event '%s' not found in schedule".formatted(eventId));
            return;
        }

        if (!activeEventIds.add(eventId)) {
            if (payload.isForce()) {
                markManualStart(properties);
                writeEnd(eventId);
                writeStart(eventId);
                payload.setResponseMessage("Event restarted ('%s')".formatted(eventId));
            } else {
                payload.setResponseMessage("Event '%s' is already running".formatted(eventId));
            }
            return;
        }

        markManualStart(properties);
        writeStart(eventId);
        payload.setResponseMessage("Event started");
    }

    private void markManualStart(EventProperties properties) {
        manualRegistrationEnds.put(properties.getId(), Instant.now().plus(properties.getDuration()));
    }

    public Set<String> getActiveEventIds() {
        return Set.copyOf(activeEventIds);
    }

    private void writeStart(String eventId) {
        EventStartPayload payload = new EventStartPayload(eventId);
        socketClient.write(BaseServiceApp.NAMESPACE, payload);
        socketClient.write(BaseServiceApp.NAMESPACE, new SendBotNotificationPayload(
                "event-start",
                Map.of("%event_name%", resolveDisplayName(eventId))
        ));
        log.info("Sent event start payload. eventId={}", eventId);
    }

    private String resolveDisplayName(String eventId) {
        return scheduleConfig.get().getEvents().stream()
                .filter(schedule -> schedule.getId().equals(eventId))
                .map(EventProperties::getDisplayName)
                .filter(displayName -> displayName != null && !displayName.isBlank())
                .findFirst()
                .orElse(eventId);
    }

    private void writeEnd(String eventId) {
        EventEndPayload payload = new EventEndPayload(eventId);
        socketClient.write(BaseServiceApp.NAMESPACE, payload);
        log.info("Sent event end payload. eventId={}", eventId);
    }

}
