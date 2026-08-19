package dev.matswuuu.simulator.schedule;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.App;
import dev.matswuuu.simulator.event.EventStartPayload;
import dev.matswuuu.simulator.event.ManualStartPayload;
import lombok.extern.slf4j.Slf4j;
import ru.cristalix.core.network.Capability;
import ru.cristalix.core.network.ISocketClient;

import java.time.Duration;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
public class EventSchedulerService {

    private static final int START_TOLERANCE_SECONDS = 60;

    private final ISocketClient socketClient;
    private final ConfigSupplier<EventConfig> scheduleConfig;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    private final Set<String> startedEventIds = new HashSet<>();

    public EventSchedulerService(ISocketClient socketClient,
                                 ConfigSupplier<EventConfig> scheduleConfig) {
        this.socketClient = socketClient;
        this.scheduleConfig = scheduleConfig;
    }

    public void init() {
        socketClient.registerCapabilities(
                Capability.builder()
                        .className(EventStartPayload.class.getName())
                        .namespace(App.NAMESPACE)
                        .notification(true)
                        .build()
        );
        socketClient.registerCapabilities(
                Capability.builder()
                        .className(ManualStartPayload.class.getName())
                        .namespace(App.NAMESPACE)
                        .notification(true)
                        .build()
        );
        socketClient.addListener(ManualStartPayload.class, (_, payload) ->
                handleManualStart(payload.getEventId()));

        scheduler.scheduleAtFixedRate(this::checkEventStart, 0, 1, TimeUnit.MINUTES);
    }

    public void destroy() {
        scheduler.shutdownNow();
    }

    private void checkEventStart() {
        LocalTime now = LocalTime.now();
        startedEventIds.removeIf(id -> scheduleConfig.get().getEvents().stream()
                .noneMatch(schedule -> schedule.getId().equals(id)
                        && schedule.getTimes().stream()
                        .anyMatch(time -> Duration.between(time, now).abs().getSeconds() <= START_TOLERANCE_SECONDS)));
        scheduleConfig.get().getEvents().stream()
                .filter(schedule -> !startedEventIds.contains(schedule.getId()))
                .filter(schedule -> schedule.getTimes().stream()
                        .anyMatch(time -> Duration.between(time, now).abs().getSeconds() <= START_TOLERANCE_SECONDS))
                .findFirst()
                .ifPresent(this::startEvent);
    }

    private void startEvent(EventProperties schedule) {
        startedEventIds.add(schedule.getId());
        EventStartPayload payload = new EventStartPayload(schedule.getId());
        socketClient.write(App.NAMESPACE, payload);
        log.info("Sent event start payload. eventId={}", schedule.getId());
    }

    private void handleManualStart(String eventId) {
        scheduleConfig.get().getEvents().stream()
                .filter(schedule -> schedule.getId().equals(eventId))
                .findFirst()
                .ifPresentOrElse(
                        this::startEvent,
                        () -> log.warn("Manual start failed: event not found in schedule. eventId={}", eventId)
                );
    }

}
