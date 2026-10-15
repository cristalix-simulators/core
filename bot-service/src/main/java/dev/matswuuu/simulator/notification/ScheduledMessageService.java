package dev.matswuuu.simulator.notification;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.notification.config.MessageConfig;
import dev.matswuuu.simulator.notification.config.ScheduledMessage;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

@Slf4j
public class ScheduledMessageService {

    private final Map<String, LocalDate> lastSentDates = new ConcurrentHashMap<>();

    private final NotificationService notificationService;
    private final ConfigSupplier<MessageConfig> config;
    private final ScheduledExecutorService scheduler;

    private ScheduledFuture<?> tick;

    public ScheduledMessageService(NotificationService notificationService,
                                   ConfigSupplier<MessageConfig> config,
                                   ScheduledExecutorService scheduler) {
        this.notificationService = notificationService;
        this.config = config;
        this.scheduler = scheduler;
    }

    public void init() {
        this.tick = scheduler.scheduleAtFixedRate(() -> {
            try {
                checkAndSend();
            } catch (Exception e) {
                log.error("Failed to send message", e);
            }
        }, 0, 30, TimeUnit.SECONDS);
    }

    public void destroy() {
        tick.cancel(false);
    }

    private void checkAndSend() {
        List<ScheduledMessage> messages = config.get().getScheduledMessages();

        for (ScheduledMessage message : messages) {
            ZoneId zone = message.getZone();
            LocalDate today = LocalDate.now(zone);
            LocalTime nowMinute = LocalTime.now(zone).truncatedTo(ChronoUnit.MINUTES);

            for (LocalTime time : message.getTimes()) {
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
