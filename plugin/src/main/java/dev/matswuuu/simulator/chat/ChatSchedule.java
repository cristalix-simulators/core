package dev.matswuuu.simulator.chat;

import dev.matswuuu.simulator.chat.config.AbstractMessage;
import dev.matswuuu.simulator.chat.config.ChatConfig;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Decides which configured messages are due to be sent. Holds no bukkit or network state, and
 * is not thread safe, so it is only ever used from the main thread.
 *
 * <p>Scheduled messages are matched on the minute, per message, in the message own zone. The
 * minute is tracked per message id together with its date, so a daily message fires again the
 * next day, and so a local time repeated by a dst fall back fires only once. Random messages
 * are due once their interval has elapsed on a monotonic clock, and are picked uniformly at
 * random from the configured pool.
 */
class ChatSchedule {

    private final Map<String, LocalDateTime> lastScheduledFired = new HashMap<>();
    private final Random random;

    private long lastRandomSentAtNanos;
    private boolean randomInitialised;

    ChatSchedule() {
        this(new Random());
    }

    ChatSchedule(Random random) {
        this.random = random;
    }

    /**
     * @param config the current config, read on every check so a reload applies without a hook
     * @param clock resolves the current time for a zone
     * @return every scheduled message that is due now
     */
    List<AbstractMessage> dueScheduledMessages(ChatConfig config, Function<ZoneId, ZonedDateTime> clock) {
        List<AbstractMessage> due = new ArrayList<>();
        // Validation rejects these, but they stay reachable as null: AbstractMessage stores a null
        // times/zone as given, and a config assembled in code never sees the validator. A single
        // malformed entry must not suppress the healthy ones, so drop it and keep going.
        Set<AbstractMessage> scheduled = config.getScheduledMessages();
        if (scheduled == null || scheduled.isEmpty()) {
            return due;
        }

        for (AbstractMessage message : scheduled) {
            Set<LocalTime> times = message.getTimes();
            if (times == null || times.isEmpty() || message.getZone() == null) {
                continue;
            }

            LocalDateTime minute = clock.apply(message.getZone())
                    .truncatedTo(ChronoUnit.MINUTES)
                    .toLocalDateTime();
            if (!times.contains(minute.toLocalTime())) {
                continue;
            }

            if (minute.equals(lastScheduledFired.put(message.getId(), minute))) {
                continue;
            }

            due.add(message);
        }
        prune(scheduled);
        return due;
    }

    /**
     * @param config the current config, read on every check so a reload applies without a hook
     * @param nowNanos current value of a monotonic clock, see {@link System#nanoTime()}
     * @return the chosen random message when its interval elapsed, otherwise empty
     */
    Optional<AbstractMessage> dueRandomMessage(ChatConfig config, long nowNanos) {
        Set<AbstractMessage> configured = config.getRandomMessages();
        if (configured == null || configured.isEmpty()) {
            return Optional.empty();
        }

        if (!randomInitialised) {
            randomInitialised = true;
            lastRandomSentAtNanos = nowNanos;
            return Optional.empty();
        }

        Duration interval = config.getRandomMessageInterval();
        if (interval == null || interval.isZero() || interval.isNegative()) {
            return Optional.empty();
        }

        if (nowNanos - lastRandomSentAtNanos < interval.toNanos()) {
            return Optional.empty();
        }

        lastRandomSentAtNanos = nowNanos;
        List<AbstractMessage> pool = new ArrayList<>(configured);
        return Optional.of(pool.get(random.nextInt(pool.size())));
    }

    int trackedScheduledMessageCount() {
        return lastScheduledFired.size();
    }

    private void prune(Set<AbstractMessage> configured) {
        if (lastScheduledFired.isEmpty()) {
            return;
        }

        Set<String> ids = configured.stream()
                .map(AbstractMessage::getId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        lastScheduledFired.keySet().removeIf(id -> !ids.contains(id));
    }
}
