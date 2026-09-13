package dev.matswuuu.simulator.schedule;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.App;
import dev.matswuuu.simulator.bot.SendBotNotificationPayload;
import dev.matswuuu.simulator.event.EventEndPayload;
import dev.matswuuu.simulator.event.EventStartPayload;
import dev.matswuuu.simulator.event.ManualStartPayload;
import lombok.extern.slf4j.Slf4j;
import ru.cristalix.core.network.Capability;
import ru.cristalix.core.network.ISocketClient;

import java.time.LocalTime;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
public class EventSchedulerService {

    private final ISocketClient socketClient;
    private final ConfigSupplier<EventConfig> scheduleConfig;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    private String currentEventId;

    public EventSchedulerService(ISocketClient socketClient,
                                 ConfigSupplier<EventConfig> scheduleConfig) {
        this.socketClient = socketClient;
        this.scheduleConfig = scheduleConfig;
    }

    public void init() {
        socketClient.registerCapabilities(
                Capability.builder()
                        .className(ManualStartPayload.class.getName())
                        .namespace(App.NAMESPACE)
                        .notification(false)
                        .build()
        );
        socketClient.addListener(ManualStartPayload.class, (realmId, payload) -> {
            handleManualStart(payload);
            socketClient.forward(realmId, payload);
        });

        scheduler.scheduleAtFixedRate(this::checkEventStart, 0, 1, TimeUnit.MINUTES);
    }

    public void destroy() {
        scheduler.shutdownNow();
    }

    private void checkEventStart() {
        if (currentEventId != null && !isRegistrationOpen(currentEventId)) {
            writeEnd(currentEventId);
            currentEventId = null;
        }
        if (currentEventId != null) {
            return;
        }

        scheduleConfig.get().getEvents().stream()
                .filter(schedule -> isRegistrationOpen(schedule.getId()))
                .findFirst()
                .ifPresent(schedule -> {
                    currentEventId = schedule.getId();
                    writeStart(schedule.getId());
                });
    }

    private boolean isRegistrationOpen(String eventId) {
        return scheduleConfig.get().getEvents().stream()
                .filter(schedule -> schedule.getId().equals(eventId))
                .anyMatch(this::isRegistrationOpen);
    }

    private boolean isRegistrationOpen(EventProperties schedule) {
        long durationSeconds = schedule.getDuration().getSeconds();
        int nowSecond = LocalTime.now().toSecondOfDay();
        return schedule.getTimes().stream()
                .anyMatch(time -> (nowSecond - time.toSecondOfDay() + 86400) % 86400 < durationSeconds);
    }

    private void handleManualStart(ManualStartPayload payload) {
        String eventId = payload.getEventId();
        boolean exists = scheduleConfig.get().getEvents().stream()
                .anyMatch(schedule -> schedule.getId().equals(eventId));
        if (!exists) {
            log.warn("Manual start failed: event not found in schedule. eventId={}", eventId);
            payload.setResponseMessage("Event '%s' not found in schedule".formatted(eventId));
            return;
        }

        boolean busyWithOther = currentEventId != null && !currentEventId.equals(eventId);
        if (busyWithOther && !payload.isForce()) {
            log.warn("Manual start blocked: another event is running. currentEventId={}, eventId={}",
                    currentEventId, eventId);
            payload.setResponseMessage("Manual start blocked: another event is running ('%s'). Use force=true".formatted(currentEventId));
            return;
        }

        if (busyWithOther) {
            writeEnd(currentEventId);
            payload.setResponseMessage("Event started (replaced running event '%s')".formatted(currentEventId));
        } else {
            payload.setResponseMessage("Event started");
        }

        currentEventId = eventId;
        writeStart(eventId);
    }

    private void writeStart(String eventId) {
        EventStartPayload payload = new EventStartPayload(eventId);
        socketClient.write(App.NAMESPACE, payload);
        socketClient.write(App.NAMESPACE, new SendBotNotificationPayload(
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
        socketClient.write(App.NAMESPACE, payload);
        log.info("Sent event end payload. eventId={}", eventId);
    }

}
