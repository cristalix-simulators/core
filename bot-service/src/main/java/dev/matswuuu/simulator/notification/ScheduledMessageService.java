package dev.matswuuu.simulator.notification;

import dev.matswuuu.config.ConfigSupplier;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

@Slf4j
public class ScheduledMessageService {

    private final NotificationService notificationService;
    private final ConfigSupplier<ScheduledMessageConfig> config;
    private final ScheduledExecutorService scheduler;

    private final Map<String, LocalDate> lastSentDates = new ConcurrentHashMap<>();

    private ScheduledFuture<?> tick;

    public ScheduledMessageService(NotificationService notificationService,
                                   ConfigSupplier<ScheduledMessageConfig> config,
                                   ScheduledExecutorService scheduler) {
        this.notificationService = notificationService;
        this.config = config;
        this.scheduler = scheduler;
    }

    public void init() {
        this.tick = scheduler.scheduleAtFixedRate(this::checkAndSend, 0, 30, TimeUnit.SECONDS);
    }

    public void destroy() {
        if (tick != null) {
            tick.cancel(false);
        }
    }

    private void checkAndSend() {
        List<ScheduledMessage> messages = config.get().getMessages();
        if (messages == null || messages.isEmpty()) {
            return;
        }

        LocalDate today = LocalDate.now();
        LocalTime nowMinute = LocalTime.now().truncatedTo(ChronoUnit.MINUTES);

        for (ScheduledMessage message : messages) {
            if (message.getTimes() == null) {
                continue;
            }
            for (LocalTime time : message.getTimes()) {
                if (time == null) {
                    continue;
                }
                if (!nowMinute.equals(time.truncatedTo(ChronoUnit.MINUTES))) {
                    continue;
                }
                String key = message.getId() + "@" + time.truncatedTo(ChronoUnit.MINUTES);
                if (today.equals(lastSentDates.get(key))) {
                    continue;
                }
                lastSentDates.put(key, today);
                notificationService.send(message.getChatId(), message.getMessage());
                log.info("Sent scheduled message '{}' to chat '{}'", message.getId(), message.getChatId());
            }
        }
    }

}
